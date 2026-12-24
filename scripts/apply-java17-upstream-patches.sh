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
json_file = root / "ruoyi-common/ruoyi-common-json/src/main/java/org/dromara/common/json/enhance/JsonValueEnhancer.java"
json_test_file = root / "ruoyi-common/ruoyi-common-json/src/test/java/org/dromara/common/json/utils/JsonUtilsTest.java"
mybatis_permission_file = root / "ruoyi-common/ruoyi-common-mybatis/src/main/java/org/dromara/common/mybatis/handler/PlusDataPermissionHandler.java"
oss_client_file = root / "ruoyi-common/ruoyi-common-oss/src/main/java/org/dromara/common/oss/client/DefaultOssClientImpl.java"
abstract_oss_file = root / "ruoyi-common/ruoyi-common-oss/src/main/java/org/dromara/common/oss/client/AbstractOssClientImpl.java"
mybatis_test_file = root / "ruoyi-common/ruoyi-common-mybatis/src/test/java/org/dromara/common/mybatis/core/mapper/MybatisPlusH2IntegrationTest.java"
excel_cell_merge_file = root / "ruoyi-common/ruoyi-common-excel/src/main/java/org/dromara/common/excel/core/CellMergeHandler.java"
excel_dropdown_file = root / "ruoyi-common/ruoyi-common-excel/src/main/java/org/dromara/common/excel/core/DropDownOptions.java"
excel_down_handler_file = root / "ruoyi-common/ruoyi-common-excel/src/main/java/org/dromara/common/excel/core/ExcelDownHandler.java"
excel_builder_test_file = root / "ruoyi-common/ruoyi-common-excel/src/test/java/org/dromara/common/excel/ExcelBuilderTest.java"
workflow_global_file = root / "ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/listener/WorkflowGlobalListener.java"
workflow_start_execute_file = root / "ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/liteflow/start/StartExecuteComponent.java"
workflow_start_resume_file = root / "ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/liteflow/start/StartResumeComponent.java"
workflow_common_file = root / "ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/service/impl/FlwCommonServiceImpl.java"
workflow_task_file = root / "ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/service/impl/FlwTaskServiceImpl.java"
admin_pom_file = root / "ruoyi-admin/pom.xml"

thread = thread_file.read_text(encoding="utf-8")
tree = tree_file.read_text(encoding="utf-8")
json_source = json_file.read_text(encoding="utf-8")
json_test = json_test_file.read_text(encoding="utf-8")
mybatis_permission = mybatis_permission_file.read_text(encoding="utf-8")
oss_client = oss_client_file.read_text(encoding="utf-8")
abstract_oss = abstract_oss_file.read_text(encoding="utf-8")
mybatis_test = mybatis_test_file.read_text(encoding="utf-8")
excel_cell_merge = excel_cell_merge_file.read_text(encoding="utf-8")
excel_dropdown = excel_dropdown_file.read_text(encoding="utf-8")
excel_down_handler = excel_down_handler_file.read_text(encoding="utf-8")
excel_builder_test = excel_builder_test_file.read_text(encoding="utf-8")
workflow_global = workflow_global_file.read_text(encoding="utf-8")
workflow_start_execute = workflow_start_execute_file.read_text(encoding="utf-8")
workflow_start_resume = workflow_start_resume_file.read_text(encoding="utf-8")
workflow_common = workflow_common_file.read_text(encoding="utf-8")
workflow_task = workflow_task_file.read_text(encoding="utf-8")
admin_pom = admin_pom_file.read_text(encoding="utf-8")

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
elif "Executors.newFixedThreadPool(" not in thread or thread.count("executor.shutdownNow();") != 2:
    raise SystemExit("ThreadUtils is neither pristine nor already patched")

if "list.getFirst()" in tree:
    tree = tree.replace("list.getFirst()", "list.get(0)")
elif "list.get(0)" not in tree:
    raise SystemExit("Unexpected TreeBuildUtils source; refusing a partial patch")

old_collect = """        switch (value) {
            case null -> {
                return;
            }
            case Map<?, ?> map -> {
                map.values().forEach(child -> collectValue(child, context, visited));
                return;
            }
            case Iterable<?> iterable -> {
                iterable.forEach(child -> collectValue(child, context, visited));
                return;
            }
            default -> {
            }
        }"""
new_collect = """        if (value == null) {
            return;
        }
        if (value instanceof Map<?, ?> map) {
            map.values().forEach(child -> collectValue(child, context, visited));
            return;
        }
        if (value instanceof Iterable<?> iterable) {
            iterable.forEach(child -> collectValue(child, context, visited));
            return;
        }"""
old_render = """        switch (value) {
            case null -> {
                return jsonMapper.nullNode();
            }
            case JsonNode jsonNode -> {
                return jsonNode;
            }
            case Map<?, ?> map -> {
                return renderMap(map, context, visited);
            }
            case Iterable<?> iterable -> {
                return renderIterable(iterable, context, visited);
            }
            default -> {
            }
        }"""
new_render = """        if (value == null) {
            return jsonMapper.nullNode();
        }
        if (value instanceof JsonNode jsonNode) {
            return jsonNode;
        }
        if (value instanceof Map<?, ?> map) {
            return renderMap(map, context, visited);
        }
        if (value instanceof Iterable<?> iterable) {
            return renderIterable(iterable, context, visited);
        }"""
if old_collect in json_source and old_render in json_source:
    json_source = json_source.replace(old_collect, new_collect, 1)
    json_source = json_source.replace(old_render, new_render, 1)
elif new_collect not in json_source or new_render not in json_source:
    raise SystemExit("Unexpected JsonValueEnhancer source; refusing a partial patch")

old_test = "users.getFirst()"
new_test = "users.get(0)"
if old_test in json_test:
    json_test = json_test.replace(old_test, new_test, 1)
elif new_test not in json_test:
    raise SystemExit("Unexpected JsonUtilsTest source; refusing a partial patch")

old_mybatis_test = "page.getRecords().getFirst()"
new_mybatis_test = "page.getRecords().get(0)"
if old_mybatis_test in mybatis_test:
    mybatis_test = mybatis_test.replace(old_mybatis_test, new_mybatis_test, 1)
elif new_mybatis_test not in mybatis_test:
    raise SystemExit("Unexpected MybatisPlusH2IntegrationTest source; refusing a partial patch")

# Java 21 SequencedCollection methods are unavailable on the Java 17 baseline.
if "rows.getFirst()" in excel_cell_merge:
    excel_cell_merge = excel_cell_merge.replace("rows.getFirst()", "rows.get(0)", 1)
elif "rows.get(0)" not in excel_cell_merge:
    raise SystemExit("Unexpected CellMergeHandler source; refusing a partial patch")

old_parent_first = "parentGroupByIdMap.get(sonHowToGetParentIdFunction.apply(everySon)).getFirst()"
new_parent_first = "parentGroupByIdMap.get(sonHowToGetParentIdFunction.apply(everySon)).get(0)"
if old_parent_first in excel_dropdown:
    excel_dropdown = excel_dropdown.replace(old_parent_first, new_parent_first, 1)
elif new_parent_first not in excel_dropdown:
    raise SystemExit("Unexpected DropDownOptions source; refusing a partial patch")

for old, new in (("data.getFirst()", "data.get(0)"), ("data.removeFirst()", "data.remove(0)")):
    if old in excel_down_handler:
        excel_down_handler = excel_down_handler.replace(old, new, 1)
    elif new not in excel_down_handler:
        raise SystemExit(f"Unexpected ExcelDownHandler source for {old}; refusing a partial patch")

old_accessor = "context.getPropertyAccessors().getFirst()"
new_accessor = "context.getPropertyAccessors().get(0)"
if old_accessor in mybatis_permission:
    mybatis_permission = mybatis_permission.replace(old_accessor, new_accessor, 1)
elif new_accessor not in mybatis_permission:
    raise SystemExit("Unexpected PlusDataPermissionHandler source; refusing a partial patch")

old_virtual_executor = "this.asyncExecutor = Executors.newVirtualThreadPerTaskExecutor();"
new_virtual_executor = "this.asyncExecutor = Executors.newFixedThreadPool(Math.max(1, asyncExecutorConfig.corePoolSize()));"
if old_virtual_executor in oss_client:
    oss_client = oss_client.replace(old_virtual_executor, new_virtual_executor, 1)
elif new_virtual_executor not in oss_client:
    raise SystemExit("Unexpected DefaultOssClientImpl source; refusing a partial patch")

old_executor_close = "asyncExecutor.close();"
new_executor_close = "asyncExecutor.shutdownNow();"
if old_executor_close in abstract_oss:
    abstract_oss = abstract_oss.replace(old_executor_close, new_executor_close, 1)
elif new_executor_close not in abstract_oss:
    raise SystemExit("Unexpected AbstractOssClientImpl source; refusing a partial patch")

# The pinned ExcelBuilder tests also use Java 21 SequencedCollection accessors.
# Replace exactly the three row-list calls and the merge-range list call.
if excel_builder_test.count("rows.getFirst()") == 3:
    excel_builder_test = excel_builder_test.replace("rows.getFirst()", "rows.get(0)")
elif "rows.getFirst()" in excel_builder_test:
    raise SystemExit("Unexpected ExcelBuilderTest row access count; refusing a partial patch")

old_merge_first = "handle(rows.subList(0, 2)).getFirst().formatAsString()"
new_merge_first = "handle(rows.subList(0, 2)).get(0).formatAsString()"
if old_merge_first in excel_builder_test:
    excel_builder_test = excel_builder_test.replace(old_merge_first, new_merge_first, 1)
elif new_merge_first not in excel_builder_test:
    raise SystemExit("Unexpected ExcelBuilderTest merge range access; refusing a partial patch")

# Warm-Flow workflow module Java 21 SequencedCollection calls.
def replace_once_or_already(source, old, new, expected_count, label):
    count = source.count(old)
    if count == expected_count:
        return source.replace(old, new)
    if count == 0 and new in source:
        return source
    raise SystemExit(f"Unexpected {label} source (found {count} occurrences of {old!r}); refusing a partial patch")

workflow_global = replace_once_or_already(
    workflow_global, "nextTasks.getFirst()", "nextTasks.get(0)", 2, "WorkflowGlobalListener")
workflow_start_execute = replace_once_or_already(
    workflow_start_execute, "taskList.getFirst()", "taskList.get(0)", 1, "StartExecuteComponent")
workflow_start_resume = replace_once_or_already(
    workflow_start_resume, "taskList.getFirst()", "taskList.get(0)", 2, "StartResumeComponent")
workflow_common = replace_once_or_already(
    workflow_common, "firstBetweenNode.getFirst()", "firstBetweenNode.get(0)", 1, "FlwCommonServiceImpl")
workflow_task = replace_once_or_already(
    workflow_task, "nodeCodes.getFirst()", "nodeCodes.get(0)", 1, "FlwTaskServiceImpl")

# Java 17 runtime profile: omit only the upstream Snail AI application module.
# Keep the upstream AI sources and dependency management untouched in the pinned submodule.
old_ai_dependency = """        <!-- AI业务模块 -->
        <dependency>
            <groupId>org.dromara</groupId>
            <artifactId>ruoyi-ai</artifactId>
        </dependency>"""
new_mom_dependency = """        <!-- MOM manufacturing runtime integration -->
        <dependency>
            <groupId>com.mom</groupId>
            <artifactId>mom-ruoyi-integration</artifactId>
            <version>0.1.0-SNAPSHOT</version>
        </dependency>"""
if old_ai_dependency in admin_pom:
    admin_pom = admin_pom.replace(old_ai_dependency, new_mom_dependency, 1)
elif new_mom_dependency not in admin_pom or "<artifactId>ruoyi-ai</artifactId>" in admin_pom:
    raise SystemExit("Unexpected ruoyi-admin AI dependency block; refusing an unsafe Java 17 host patch")


thread_file.write_text(thread, encoding="utf-8")
tree_file.write_text(tree, encoding="utf-8")
json_file.write_text(json_source, encoding="utf-8")
json_test_file.write_text(json_test, encoding="utf-8")
mybatis_test_file.write_text(mybatis_test, encoding="utf-8")
excel_cell_merge_file.write_text(excel_cell_merge, encoding="utf-8")
excel_dropdown_file.write_text(excel_dropdown, encoding="utf-8")
excel_down_handler_file.write_text(excel_down_handler, encoding="utf-8")
excel_builder_test_file.write_text(excel_builder_test, encoding="utf-8")
workflow_global_file.write_text(workflow_global, encoding="utf-8")
workflow_start_execute_file.write_text(workflow_start_execute, encoding="utf-8")
workflow_start_resume_file.write_text(workflow_start_resume, encoding="utf-8")
workflow_common_file.write_text(workflow_common, encoding="utf-8")
workflow_task_file.write_text(workflow_task, encoding="utf-8")
mybatis_permission_file.write_text(mybatis_permission, encoding="utf-8")
oss_client_file.write_text(oss_client, encoding="utf-8")
abstract_oss_file.write_text(abstract_oss, encoding="utf-8")
admin_pom_file.write_text(admin_pom, encoding="utf-8")
print("Applied Java 17 compatibility changes; Snail AI is excluded from the Java 17 Admin runtime and MOM integration is wired.")
PY
