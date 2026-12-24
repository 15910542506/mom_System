#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT"

run_maven() {
  local attempt=1 status=0 mvn_cmd="${MAVEN_CMD:-mvn}"
  while [ "$attempt" -le 5 ]; do
    if "$mvn_cmd" -B -U -Dmaven.wagon.http.retryHandler.count=5 "$@" > /tmp/mom-java17-host-maven.log 2>&1; then
      cat /tmp/mom-java17-host-maven.log
      return 0
    else
      status=$?
    fi
    cat /tmp/mom-java17-host-maven.log
    if ! grep -Eiq 'status code: 429|HTTP 5[0-9][0-9]|timed out|Connection reset|Temporary failure in name resolution' /tmp/mom-java17-host-maven.log; then
      return "$status"
    fi
    if [ "$attempt" -eq 5 ]; then
      echo "Maven repository/network unavailable after $attempt attempts" >&2
      return "$status"
    fi
    local delay=$((attempt * 15))
    echo "Transient Maven repository failure; retrying in ${delay}s (attempt $attempt/5)" >&2
    sleep "$delay"
    attempt=$((attempt + 1))
  done
}

test -f .ci/snail-job/pom.xml || { echo "Pinned SnailJob source checkout is missing" >&2; exit 1; }
test -x framework/ruoyi-vue-plus/mvnw || chmod +x framework/ruoyi-vue-plus/mvnw

echo "Installing the pinned SnailJob 2.0.2 client required by the RuoYi scheduler..."
(cd .ci/snail-job && run_maven -Djava.version=17 -Dmaven.compiler.source=17 -Dmaven.compiler.target=17 -pl snail-job-client-starter -am -DskipTests install)

echo "Installing RuoYi modules required by MOM runtime integration..."
(cd framework/ruoyi-vue-plus && MAVEN_CMD=./mvnw run_maven -Djava.version=17 -pl ruoyi-common/ruoyi-common-bom,ruoyi-common/ruoyi-common-satoken,ruoyi-common/ruoyi-common-mybatis,ruoyi-modules/ruoyi-system,ruoyi-modules/ruoyi-job,ruoyi-modules/ruoyi-workflow -am -DskipTests install)

echo "Installing complete MOM runtime integration reactor..."
run_maven -f mom-extensions/pom.xml -Pruoyi-integration -DskipTests install

echo "Packaging full RuoYi Admin executable with Java 17..."
(cd framework/ruoyi-vue-plus && MAVEN_CMD=./mvnw run_maven -Djava.version=17 -pl ruoyi-admin -am -DskipTests package)

python3 - <<'PY'
from pathlib import Path
import zipfile

jar = Path("framework/ruoyi-vue-plus/ruoyi-admin/target/ruoyi-admin.jar")
if not jar.is_file():
    raise SystemExit(f"Expected executable JAR was not created: {jar}")
with zipfile.ZipFile(jar) as archive:
    names = archive.namelist()
    libs = [name.rsplit("/", 1)[-1].lower() for name in names if name.startswith("BOOT-INF/lib/")]
    if not any("mom-ruoyi-integration" in name for name in libs):
        raise SystemExit("MOM RuoYi integration is missing from the executable JAR")
    if any("snail-ai" in name or "ruoyi-ai-" in name for name in libs):
        raise SystemExit("Snail AI / ruoyi-ai unexpectedly remains in the Java 17 runtime")
    app_classes = [name for name in names if name.startswith("BOOT-INF/classes/") and name.endswith(".class")]
    if not app_classes:
        raise SystemExit("Executable JAR contains no application classes")
print(f"Verified executable JAR: {jar} ({jar.stat().st_size} bytes), MOM integration present, Snail AI excluded")
PY
