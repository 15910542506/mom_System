#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SUBMODULE="$ROOT/framework/ruoyi-vue-plus"
python3 - "$SUBMODULE" <<'PY'
from pathlib import Path
import sys

root = Path(sys.argv[1])
thread_file = root / "ruoyi-common/ruoyi-common-core/src/main/java/org/dromara/common/core/utils/ThreadUtils.java"
tree_file = root / "ruoyi-common/ruoyi-common-core/src/main/java/org/dromara/common/core/utils/TreeBuildUtils.java"

thread = thread_file.read_text(encoding="utf-8")
tree = tree_file.read_text(encoding="utf-8")

old_runnable = """        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (Runnable runnable : runnableList) {"""
new_runnable = """        ExecutorService executor = Executors.newFixedThreadPool(
            Math.max(1, Math.min(runnableList.length, Runtime.getRuntime().availableProcessors())));
        try {
            for (Runnable runnable : runnableList) {"""
old_supplier = """        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (Supplier<T> supplier : supplierList) {"""
new_supplier = """        ExecutorService executor = Executors.newFixedThreadPool(
            Math.max(1, Math.min(supplierList.size(), Runtime.getRuntime().availableProcessors())));
        try {
            for (Supplier<T> supplier : supplierList) {"""
old_catch = """            throw new RuntimeException("线程执行异常：" + cause.getMessage(), cause);
        }
"""
new_catch = """            throw new RuntimeException("线程执行异常：" + cause.getMessage(), cause);
        } finally {
            executor.shutdownNow();
        }
"""
if "newVirtualThreadPerTaskExecutor" in thread:
    if thread.count(old_runnable) != 1 or thread.count(old_supplier) != 1 or thread.count(old_catch) != 2:
        raise SystemExit("Unexpected ThreadUtils source; refusing a partial patch")
    thread = thread.replace(old_runnable, new_runnable, 1)
    thread = thread.replace(old_supplier, new_supplier, 1)
    thread = thread.replace(old_catch, new_catch)
elif "Executors.newFixedThreadPool(" not in thread or "executor.shutdownNow();" not in thread:
    raise SystemExit("ThreadUtils is neither pristine nor already patched")

if "list.getFirst()" in tree:
    tree = tree.replace("list.getFirst()", "list.get(0)")
elif "list.get(0)" not in tree:
    raise SystemExit("Unexpected TreeBuildUtils source; refusing a partial patch")

thread_file.write_text(thread, encoding="utf-8")
tree_file.write_text(tree, encoding="utf-8")
print("Applied Java 17 compatibility changes to pinned RuoYi sources.")
PY
