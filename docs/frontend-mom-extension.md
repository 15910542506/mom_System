# MOM 前端扩展集成

## 结构与构建

上游 Vue 子模块固定在 `frontend/plus-ui`，本仓库维护的 MOM 页面和 API 不直接改写上游仓库，而放在 `frontend/mom-ui/src`。构建前必须执行：

- Linux / CI：`./scripts/apply-mom-frontend-overlay.sh`
- Windows：`scripts/windows/build-frontend.ps1` 会自动复制 overlay

overlay 将 MOM API 封装复制到 `frontend/plus-ui/src/api/mom`，将页面复制到 `frontend/plus-ui/src/views/mom`。RuoYi-Vue-Plus 的动态路由通过 `views/**/*.vue` 预建映射表，因此菜单 component 使用 `mom/material/index` 等路径即可加载。不要直接在下载包中的子模块文件里手工维护 MOM 页面；源文件应修改 `frontend/mom-ui`。

## 当前已集成的主数据页面

| 页面 | 路由 component | 列表/创建/编辑接口 |
|---|---|---|
| 物料档案 | `mom/material/index` | `/mom/api/v1/materials` |
| 仓库档案 | `mom/warehouse/index` | `/mom/api/v1/warehouses` |
| 供应商档案 | `mom/supplier/index` | `/mom/api/v1/suppliers` |
| 客户档案 | `mom/customer/index` | `/mom/api/v1/customers` |
| 库存查询 | `mom/inventory/index` | `/mom/api/v1/inventory/balances/**`、`/mom/api/v1/inventory/transactions` |
| 采购订单 | `mom/purchase-order/index` | `/mom/api/v1/purchase-orders`、`/drafts`、`/{purchaseOrderNo}/release` |
| 采购收货 | `mom/purchase-receipt/index` | `/mom/api/v1/purchase-receipts`、`/mom/api/v1/purchase-orders/{purchaseOrderNo}` |
| BOM管理 | `mom/bom/index` | `/mom/api/v1/boms/effective`、`/mom/api/v1/boms/drafts`、`/mom/api/v1/boms/{bomId}/release` |
| 工艺路线 | `mom/routing/index` | `/mom/api/v1/routings/effective`、`/mom/api/v1/routings/drafts`、`/mom/api/v1/routings/{routingId}/release` |
| MRP计划 | `mom/mrp/index` | `/mom/api/v1/mrp/material-requirements/calculate` |
| 生产执行 | `mom/production/index` | `/mom/api/v1/sales-orders`、`/mom/api/v1/production-orders`、`/mom/api/v1/work-orders`、`/mom/api/v1/work-reports`、`/mom/api/v1/work-orders/{workOrderNo}/progress` |
| 质量管理 | `mom/quality/index` | `/mom/api/v1/quality/plans`、`/mom/api/v1/quality/plans/drafts`、`/mom/api/v1/quality/plans/{planId}/release`、`/mom/api/v1/quality/inspection-lots`、`/mom/api/v1/quality/inspection-lots/{lotNo}/results`、`/mom/api/v1/quality/nonconformances/{ncrNo}`、`/mom/api/v1/quality/nonconformances/{ncrNo}/disposition`、`/mom/api/v1/quality/nonconformances/{ncrNo}/close` |
| 生产追溯 | `mom/trace/index` | `/mom/api/v1/production-trace/work-orders/{workOrderNo}` |
| 完工入库与销售发货 | `mom/shipping/index` | `/mom/api/v1/finished-goods/receipts`、`/mom/api/v1/sales-shipments`、`/mom/api/v1/sales-orders` |

页面复用统一主数据表格/编辑组件，保留 RuoYi 现有登录态、Axios 请求拦截器、按钮权限指令和分页组件。后端仍是权限最终执行者；前端按钮隐藏不构成安全边界。

## 菜单与权限

在应用 RuoYi 基础 SQL 和 MOM schema migration 后，执行 `db/integration/V002__ruoyi_mom_master_data_menu.sql`。脚本建立“制造管理”目录及七个业务页面菜单。随后在系统管理→角色管理中，仅给业务角色分配对应的 `mom:*:query` 菜单权限，并按岗位授予脚本创建的 add/edit 按钮权限；库存页面还需要 `mom:inventory:transaction:query`。采购订单还需按岗位授予 `mom:purchase-order:add` 和 `mom:purchase-order:release`；采购收货过账需单独授予 `mom:purchase-receipt:post`；手工库存领用、退回和调整分别授予 `mom:inventory:issue:add`、`mom:inventory:return:add`、`mom:inventory:adjustment:add`；BOM草稿/发布分别授予 `mom:bom:add`、`mom:bom:release`；工艺路线草稿/发布分别授予 `mom:routing:add`、`mom:routing:release`；MRP计算授予 `mom:mrp:calculate`；生产订单、工单、派工、报工和工单专用物料领退料按岗位分别授予 `mom:production-order:add/release`、`mom:work-order:query/add/release/dispatch`、`mom:work-report:add`、`mom:work-order-material:add`、`mom:work-order-material:supplement:approve`、`mom:work-order-material:post`、`mom:wip:transfer`；质量计划维护按岗位授予 `mom:quality:plan:add/query/release`；质量检验和NCR按岗位授予 `mom:quality:lot:add/query`、`mom:quality:result:add`、`mom:quality:ncr:query/disposition/close`；生产追溯授予 `mom:production-trace:query`；质量人员读取工单及工序来源时还需要 `mom:work-order:query`；完工入库和销售发货分别授予 `mom:finished-goods:receipt:add`、`mom:sales-shipment:add`。质量计划管理当前不在此页面范围内，检验批创建需使用已发布且有效的质量计划ID。采购收货和生产工单领退料不应绕过各自业务流程使用手工库存事务。当前 UI 尚未提供状态启停操作，因此不要提前授予 status 权限，也不要把 MOM 权限授予所有角色。

## 当前范围与验收限制

当前前端页面覆盖物料、仓库、供应商和客户的列表、新增、编辑，库存余额和事务流水查询，采购订单查询/草稿创建/发布，以及采购收货多明细过账、手工库存领用/退回/盘点调整。采购订单草稿页面目前录入单条采购明细；采购收货页面可选择已发布或部分收货订单，按订单行登记本次收货、合格和不合格数量，并调用后端过账接口。尚未覆盖主数据状态启停交互、多明细采购订单、生产工单物料申请的专用交互、BOM/工艺替代料维护、生产订单、工单、工序派工和报工、工单专用领料/退料/补料、工序WIP流转、质量、完工入库和销售页面。页面构建成功只证明 Vue/TypeScript 可编译；仍需在完整 RuoYi Admin 宿主启动后验证动态菜单、权限、登录态、API base path 与真实 MySQL 数据。


质量返工关闭门禁：选择 REWORK 处置后由后端自动创建返工工单。NCR 不允许立即关闭；必须先完成返工工单全部计划数量，再创建来源为该返工工单工序的 FINAL 复检批，且复检批 PASSED、合格数量覆盖返工工单计划数量，后端才允许关闭 NCR。质量计划只能先保存 DRAFT，至少包含一项必检特性后才能 RELEASED；检验批仅引用当前租户、物料、检验类型和有效期均匹配的已发布计划。
