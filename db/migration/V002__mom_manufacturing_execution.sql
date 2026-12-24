-- MOM manufacturing execution and inventory closed-loop schema (MySQL 8.0).
-- V002: apply after V001 in a disposable database first.
-- Every tenant-owned table includes tenant_id. The trusted tenant interceptor supplies it.

CREATE TABLE mom_work_order (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, org_id BIGINT NOT NULL,
 work_order_no VARCHAR(64) NOT NULL, source_order_no VARCHAR(64) NULL,
 product_id BIGINT NOT NULL, product_code VARCHAR(64) NOT NULL, product_name VARCHAR(160) NOT NULL,
 bom_id BIGINT NULL, routing_id BIGINT NULL, plan_qty DECIMAL(18,4) NOT NULL,
 completed_qty DECIMAL(18,4) NOT NULL DEFAULT 0, scrapped_qty DECIMAL(18,4) NOT NULL DEFAULT 0,
 unit_code VARCHAR(24) NOT NULL, plan_start_at DATETIME NULL, plan_end_at DATETIME NULL,
 actual_start_at DATETIME NULL, actual_end_at DATETIME NULL, status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
 version_no INT NOT NULL DEFAULT 0, created_by BIGINT NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_wo_no(tenant_id,work_order_no),
 UNIQUE KEY uk_mom_wo_id(tenant_id,id), KEY idx_mom_wo_status(tenant_id,org_id,status),
 CONSTRAINT ck_mom_wo_qty CHECK(plan_qty>0 AND completed_qty>=0 AND scrapped_qty>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Production work order';

CREATE TABLE mom_work_order_operation (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, work_order_id BIGINT NOT NULL,
 operation_seq INT NOT NULL, operation_code VARCHAR(64) NOT NULL, operation_name VARCHAR(160) NOT NULL,
 work_center_id BIGINT NULL, plan_qty DECIMAL(18,4) NOT NULL, good_qty DECIMAL(18,4) NOT NULL DEFAULT 0,
 scrap_qty DECIMAL(18,4) NOT NULL DEFAULT 0, wip_in_qty DECIMAL(18,4) NOT NULL DEFAULT 0,
 wip_out_qty DECIMAL(18,4) NOT NULL DEFAULT 0, status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
 actual_start_at DATETIME NULL, actual_end_at DATETIME NULL, version_no INT NOT NULL DEFAULT 0,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_woo_id(tenant_id,id),
 UNIQUE KEY uk_mom_woo_seq(tenant_id,work_order_id,operation_seq),
 KEY idx_mom_woo_status(tenant_id,work_order_id,status),
 CONSTRAINT ck_mom_woo_qty CHECK(plan_qty>0 AND good_qty>=0 AND scrap_qty>=0 AND wip_in_qty>=0 AND wip_out_qty>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Work order operation';

CREATE TABLE mom_report_record (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, report_no VARCHAR(64) NOT NULL,
 work_order_id BIGINT NOT NULL, operation_id BIGINT NOT NULL, worker_id BIGINT NOT NULL,
 team_id BIGINT NULL, reported_qty DECIMAL(18,4) NOT NULL, good_qty DECIMAL(18,4) NOT NULL,
 scrap_qty DECIMAL(18,4) NOT NULL DEFAULT 0, rework_qty DECIMAL(18,4) NOT NULL DEFAULT 0,
 start_at DATETIME NULL, end_at DATETIME NOT NULL, status VARCHAR(24) NOT NULL DEFAULT 'SUBMITTED',
 submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, remark VARCHAR(500) NULL,
 created_by BIGINT NOT NULL, PRIMARY KEY(id), UNIQUE KEY uk_mom_report_no(tenant_id,report_no),
 UNIQUE KEY uk_mom_report_id(tenant_id,id),
 KEY idx_mom_report_wo_op(tenant_id,work_order_id,operation_id,submitted_at),
 KEY idx_mom_report_worker(tenant_id,worker_id,submitted_at),
 CONSTRAINT ck_mom_report_qty CHECK(reported_qty>0 AND good_qty>=0 AND scrap_qty>=0 AND rework_qty>=0 AND reported_qty=good_qty+scrap_qty+rework_qty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Production reporting';

CREATE TABLE mom_inventory_balance (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, warehouse_id BIGINT NOT NULL,
 item_type VARCHAR(20) NOT NULL, item_id BIGINT NOT NULL, item_code VARCHAR(64) NOT NULL,
 lot_no VARCHAR(96) NOT NULL DEFAULT '', qty_on_hand DECIMAL(18,4) NOT NULL DEFAULT 0,
 qty_reserved DECIMAL(18,4) NOT NULL DEFAULT 0, version_no INT NOT NULL DEFAULT 0,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_inv_balance(tenant_id,warehouse_id,item_type,item_id,lot_no),
 KEY idx_mom_inv_item(tenant_id,item_type,item_id),
 CONSTRAINT ck_mom_inv_balance CHECK(qty_on_hand>=0 AND qty_reserved>=0 AND qty_reserved<=qty_on_hand)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Inventory balance projection';

CREATE TABLE mom_inventory_transaction (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, transaction_no VARCHAR(64) NOT NULL,
 transaction_type VARCHAR(24) NOT NULL COMMENT 'ISSUE, RETURN, SUPPLEMENT, WIP_RECEIPT, FG_RECEIPT, SHIPMENT, REVERSAL',
 direction VARCHAR(8) NOT NULL COMMENT 'IN or OUT', source_type VARCHAR(32) NOT NULL,
 source_id BIGINT NOT NULL, source_line_id BIGINT NULL, work_order_id BIGINT NULL,
 operation_id BIGINT NULL, warehouse_id BIGINT NOT NULL, item_type VARCHAR(20) NOT NULL,
 item_id BIGINT NOT NULL, item_code VARCHAR(64) NOT NULL, lot_no VARCHAR(96) NOT NULL DEFAULT '',
 quantity DECIMAL(18,4) NOT NULL, unit_code VARCHAR(24) NOT NULL, occurred_at DATETIME NOT NULL,
 posted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, posted_by BIGINT NOT NULL,
 reversal_of BIGINT NULL, remark VARCHAR(500) NULL,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_inv_txn_no(tenant_id,transaction_no),
 UNIQUE KEY uk_mom_inv_txn_id(tenant_id,id),
 KEY idx_mom_inv_txn_source(tenant_id,source_type,source_id),
 KEY idx_mom_inv_txn_item(tenant_id,warehouse_id,item_type,item_id,occurred_at),
 KEY idx_mom_inv_txn_wo(tenant_id,work_order_id,operation_id),
 CONSTRAINT ck_mom_inv_txn_qty CHECK(quantity>0),
 CONSTRAINT ck_mom_inv_txn_dir CHECK(direction IN('IN','OUT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Immutable inventory ledger';

CREATE TABLE mom_material_request (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, request_no VARCHAR(64) NOT NULL,
 request_type VARCHAR(20) NOT NULL COMMENT 'ISSUE, RETURN, SUPPLEMENT',
 work_order_id BIGINT NOT NULL, operation_id BIGINT NULL, warehouse_id BIGINT NOT NULL,
 status VARCHAR(24) NOT NULL DEFAULT 'DRAFT', requested_by BIGINT NOT NULL,
 requested_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, posted_by BIGINT NULL,
 posted_at DATETIME NULL, remark VARCHAR(500) NULL,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_material_req_no(tenant_id,request_no),
 UNIQUE KEY uk_mom_material_req_id(tenant_id,id),
 KEY idx_mom_material_req_wo(tenant_id,work_order_id,request_type,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Material issue return supplement';

CREATE TABLE mom_material_request_line (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, request_id BIGINT NOT NULL,
 line_no INT NOT NULL, material_id BIGINT NOT NULL, material_code VARCHAR(64) NOT NULL,
 material_name VARCHAR(160) NOT NULL, lot_no VARCHAR(96) NULL,
 requested_qty DECIMAL(18,4) NOT NULL, posted_qty DECIMAL(18,4) NOT NULL DEFAULT 0,
 returned_qty DECIMAL(18,4) NOT NULL DEFAULT 0, unit_code VARCHAR(24) NOT NULL,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_material_line(tenant_id,request_id,line_no),
 KEY idx_mom_material_line_item(tenant_id,material_id,lot_no),
 CONSTRAINT ck_mom_material_line_qty CHECK(requested_qty>0 AND posted_qty>=0 AND returned_qty>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Material request lines';

CREATE TABLE mom_wip_transfer (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, transfer_no VARCHAR(64) NOT NULL,
 work_order_id BIGINT NOT NULL, from_operation_id BIGINT NOT NULL, to_operation_id BIGINT NOT NULL,
 quantity DECIMAL(18,4) NOT NULL, good_qty DECIMAL(18,4) NOT NULL,
 rejected_qty DECIMAL(18,4) NOT NULL DEFAULT 0, status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
 sent_by BIGINT NOT NULL, sent_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 received_by BIGINT NULL, received_at DATETIME NULL, remark VARCHAR(500) NULL,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_wip_transfer_no(tenant_id,transfer_no),
 UNIQUE KEY uk_mom_wip_transfer_id(tenant_id,id),
 KEY idx_mom_wip_route(tenant_id,work_order_id,from_operation_id,to_operation_id,status),
 CONSTRAINT ck_mom_wip_qty CHECK(quantity>0 AND good_qty>=0 AND rejected_qty>=0 AND quantity=good_qty+rejected_qty),
 CONSTRAINT ck_mom_wip_ops CHECK(from_operation_id<>to_operation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Inter-operation WIP transfer';

CREATE TABLE mom_quality_inspection (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, inspection_no VARCHAR(64) NOT NULL,
 inspection_type VARCHAR(24) NOT NULL COMMENT 'FIRST_ARTICLE, IN_PROCESS, FINAL',
 source_type VARCHAR(24) NOT NULL COMMENT 'REPORT, WIP_TRANSFER, WORK_ORDER',
 source_id BIGINT NOT NULL, work_order_id BIGINT NOT NULL, operation_id BIGINT NULL,
 inspected_qty DECIMAL(18,4) NOT NULL, passed_qty DECIMAL(18,4) NOT NULL DEFAULT 0,
 failed_qty DECIMAL(18,4) NOT NULL DEFAULT 0, result VARCHAR(20) NOT NULL DEFAULT 'PENDING',
 inspector_id BIGINT NULL, inspected_at DATETIME NULL,
 disposition VARCHAR(24) NULL COMMENT 'REWORK, SCRAP, CONCESSION, RETURN',
 remark VARCHAR(500) NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_inspection_no(tenant_id,inspection_no),
 UNIQUE KEY uk_mom_inspection_id(tenant_id,id),
 KEY idx_mom_inspection_source(tenant_id,source_type,source_id),
 KEY idx_mom_inspection_wo(tenant_id,work_order_id,result),
 CONSTRAINT ck_mom_inspection_qty CHECK(inspected_qty>0 AND passed_qty>=0 AND failed_qty>=0 AND inspected_qty=passed_qty+failed_qty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Quality inspection';

CREATE TABLE mom_quality_defect (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, inspection_id BIGINT NOT NULL,
 defect_code VARCHAR(64) NOT NULL, defect_name VARCHAR(160) NOT NULL,
 defect_qty DECIMAL(18,4) NOT NULL, severity VARCHAR(20) NOT NULL DEFAULT 'MINOR',
 disposition VARCHAR(24) NOT NULL, rework_order_id BIGINT NULL, remark VARCHAR(500) NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(id),
 KEY idx_mom_defect_inspection(tenant_id,inspection_id),
 KEY idx_mom_defect_rework(tenant_id,rework_order_id),
 CONSTRAINT ck_mom_defect_qty CHECK(defect_qty>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Quality defects';

CREATE TABLE mom_rework_order (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, rework_no VARCHAR(64) NOT NULL,
 source_work_order_id BIGINT NOT NULL, source_inspection_id BIGINT NOT NULL,
 source_operation_id BIGINT NULL, rework_qty DECIMAL(18,4) NOT NULL,
 completed_qty DECIMAL(18,4) NOT NULL DEFAULT 0, status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
 reason VARCHAR(500) NOT NULL, created_by BIGINT NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, completed_at DATETIME NULL,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_rework_no(tenant_id,rework_no),
 UNIQUE KEY uk_mom_rework_id(tenant_id,id),
 KEY idx_mom_rework_source(tenant_id,source_work_order_id,source_inspection_id),
 CONSTRAINT ck_mom_rework_qty CHECK(rework_qty>0 AND completed_qty>=0 AND completed_qty<=rework_qty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Rework order';

CREATE TABLE mom_finished_goods_receipt (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, receipt_no VARCHAR(64) NOT NULL,
 work_order_id BIGINT NOT NULL, warehouse_id BIGINT NOT NULL, product_id BIGINT NOT NULL,
 product_code VARCHAR(64) NOT NULL, lot_no VARCHAR(96) NOT NULL,
 receipt_qty DECIMAL(18,4) NOT NULL, status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
 received_by BIGINT NULL, received_at DATETIME NULL, inventory_transaction_id BIGINT NULL,
 remark VARCHAR(500) NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_fg_receipt_no(tenant_id,receipt_no),
 UNIQUE KEY uk_mom_fg_receipt_id(tenant_id,id),
 KEY idx_mom_fg_receipt_wo(tenant_id,work_order_id,status),
 CONSTRAINT ck_mom_fg_receipt_qty CHECK(receipt_qty>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Finished goods receipt';

CREATE TABLE mom_sales_shipment (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, shipment_no VARCHAR(64) NOT NULL,
 sales_order_no VARCHAR(64) NOT NULL, customer_id BIGINT NOT NULL, warehouse_id BIGINT NOT NULL,
 status VARCHAR(24) NOT NULL DEFAULT 'DRAFT', shipped_at DATETIME NULL, shipped_by BIGINT NULL,
 remark VARCHAR(500) NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_shipment_no(tenant_id,shipment_no),
 UNIQUE KEY uk_mom_shipment_id(tenant_id,id),
 KEY idx_mom_shipment_sales(tenant_id,sales_order_no,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Sales shipment';

CREATE TABLE mom_sales_shipment_line (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, shipment_id BIGINT NOT NULL,
 line_no INT NOT NULL, product_id BIGINT NOT NULL, product_code VARCHAR(64) NOT NULL,
 lot_no VARCHAR(96) NOT NULL, shipped_qty DECIMAL(18,4) NOT NULL,
 unit_code VARCHAR(24) NOT NULL, inventory_transaction_id BIGINT NULL,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_shipment_line(tenant_id,shipment_id,line_no),
 KEY idx_mom_shipment_product(tenant_id,product_id,lot_no),
 CONSTRAINT ck_mom_shipment_qty CHECK(shipped_qty>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Sales shipment lines';

CREATE TABLE mom_trace_event (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, event_no VARCHAR(64) NOT NULL,
 event_type VARCHAR(32) NOT NULL, object_type VARCHAR(32) NOT NULL, object_id BIGINT NOT NULL,
 work_order_id BIGINT NULL, operation_id BIGINT NULL, report_id BIGINT NULL,
 material_transaction_id BIGINT NULL, quality_inspection_id BIGINT NULL,
 inventory_transaction_id BIGINT NULL, event_at DATETIME NOT NULL, actor_id BIGINT NOT NULL,
 payload JSON NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_trace_event_no(tenant_id,event_no),
 KEY idx_mom_trace_object(tenant_id,object_type,object_id,event_at),
 KEY idx_mom_trace_work_order(tenant_id,work_order_id,event_at),
 KEY idx_mom_trace_report(tenant_id,report_id),
 KEY idx_mom_trace_inventory(tenant_id,inventory_transaction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Append-only production genealogy';

-- Cross-table ownership and state invariants are enforced by tenant-scoped application
-- services in one DB transaction. Posted inventory transactions are immutable; corrections
-- use compensating transactions. Never accept tenant_id from client DTOs.
