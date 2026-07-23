CREATE TABLE IF NOT EXISTS users (
  id INT UNSIGNED PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID（10位数字）',
  user_status TINYINT DEFAULT 1 COMMENT '0-禁用 1-正常',
  pfpkey VARCHAR(255) NOT NULL ,
  phone_num VARCHAR(20) COMMENT '手机号',
  last_login_role INT UNSIGNED COMMENT '最后登录角色ID',
  total_media_size bigint UNSIGNED DEFAULT 0 COMMENT '用户已使用媒体空间',
  max_media_size bigint UNSIGNED DEFAULT 209715200 COMMENT '默认用户最大媒体空间:200m',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_pfpkey (pfpkey)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS roles (
  id INT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
  avatar_url VARCHAR(100) COMMENT '角色头像URL',
  id_front_url VARCHAR(100) COMMENT '身份证正面URL',
  id_back_url VARCHAR(100) COMMENT '身份证反面URL',
  phone_num VARCHAR(20) COMMENT '手机号码',
  country_code VARCHAR(10) DEFAULT '+86' COMMENT '区号',
  role_name VARCHAR(100) NOT NULL COMMENT '营业执照上的名称,必填。如果角色是顾客或运维，默认是微信用户名',
  role_type CHAR(20) NOT NULL DEFAULT '顾客' COMMENT '角色类型(顾客, 商家, 运维)',
  role_status TINYINT UNSIGNED NOT NULL COMMENT '角色状态(0-营业中 1-审核中 2-未正常营业)如果角色类型是顾客、运维,则(0-正常)',
  business_license_url VARCHAR(100)  COMMENT '营业执照URL',
  social_credit_code VARCHAR(100) UNIQUE COMMENT '统一社会信用代码',
  business_term CHAR(20) COMMENT '营业执照有效期(YYYY-MM-DD)',
  business_type VARCHAR(20) COMMENT '企业类型（个体/公司/合作社）',
  registration_date CHAR(20) COMMENT '注册日期(YYYY年MM月DD日)',
  operator VARCHAR(50) COMMENT '实际经营者姓名',
  business_scope TEXT COMMENT '经营范围描述',
  business_address VARCHAR(255) COMMENT '实际经营场所地址',
  additional_id VARCHAR(56) COMMENT '补充说明信息',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE INDEX idx_roles_status_type ON roles (role_status, role_type, role_name, avatar_url);

CREATE TABLE IF NOT EXISTS user_role (
  id INT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
  user_id INT UNSIGNED NOT NULL,
  role_id INT UNSIGNED NOT NULL,
  association_status TINYINT DEFAULT 1 COMMENT '0-禁用 1-正常',
  last_used DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最近登录时间',
  login_count SMALLINT UNSIGNED DEFAULT 0 COMMENT '登录次数',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_role (user_id, role_id),
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (role_id) REFERENCES roles(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS access_token_call_record (
  id INT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
  user_type VARCHAR(20) NOT NULL COMMENT '用户类型(tourist,user)',
  open_id VARCHAR(255) NOT NULL,
  role_id INT,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS media_files (
  id bigint NOT NULL AUTO_INCREMENT,
  purpose varchar(20) NOT NULL COMMENT '用途,包括:AVATAR,PRODUCTDETAIL,PRODUCTVIDEO,SPECIFICATIONS,
  BUSINESSLICENSE,CRITIQUE,IDFRONT,IDBACK,ROLEQUALIFICATION',
  file_type varchar(20) NOT NULL COMMENT '文件类型：image, video',
  file_size bigint NOT NULL COMMENT '文件大小（字节）',
  full_url varchar(100) NOT NULL COMMENT '完整访问URL',
  thumbnail_url varchar(100) DEFAULT NULL COMMENT '缩略图URL',
  mark_as_deleted tinyint(1) NOT NULL DEFAULT '0' COMMENT '标记是否已删除',
  role_id INT DEFAULT NULL COMMENT '关联角色ID',
  product_id INT DEFAULT NULL COMMENT '关联产品ID',
  is_public tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否公开访问',
  created_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_mark_as_deleted` (`mark_as_deleted`),
  KEY `idx_is_public` (`is_public`),
  KEY `idx_file_type` (`file_type`),
  KEY `idx_product_id` (`product_id`),
  KEY `idx_purpose` (`purpose`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='媒体文件表';

CREATE TABLE IF NOT EXISTS role_qualification (
  id INT NOT NULL AUTO_INCREMENT,
  role_id INT UNSIGNED NOT NULL,
  title VARCHAR(70)  NOT NULL,
  quarantine_report_media_url varchar(100) NOT NULL,
  expiration_time DATETIME NOT NULL,
  created_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_role_id` (`role_id`)
  )ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商家资质列表';

CREATE TABLE IF NOT EXISTS roles_log (
  id INT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
  role_id INT UNSIGNED NOT NULL,
  avatar_url VARCHAR(255) COMMENT '角色头像URL',
  id_front_url VARCHAR(255) COMMENT '身份证正面URL',
  id_back_url VARCHAR(255) COMMENT '身份证反面URL',
  phone_num VARCHAR(20) COMMENT '手机号码',
  country_code VARCHAR(10) DEFAULT '+86' COMMENT '区号',
  role_name VARCHAR(100) NOT NULL COMMENT '营业执照上的名称,必填。如果角色是顾客或运维，默认是微信用户名',
  role_type CHAR(20) NOT NULL DEFAULT '顾客' COMMENT '角色类型(顾客, 商家, 运维)',
  role_status TINYINT UNSIGNED NOT NULL COMMENT '角色状态(0-营业中 1-审核中 2-未正常营业)',
  business_license_url VARCHAR(255) COMMENT '营业执照URL',
  social_credit_code VARCHAR(50) COMMENT '统一社会信用代码',
  business_term CHAR(20) COMMENT '营业执照有效期(YYYY-MM-DD)',
  business_type VARCHAR(20) COMMENT '企业类型（个体/公司/合作社）',
  registration_date CHAR(20) COMMENT '注册日期(YYYY年MM月DD日)',
  operator VARCHAR(50) COMMENT '实际经营者姓名',
  business_scope TEXT COMMENT '经营范围描述',
  business_address VARCHAR(255) COMMENT '实际经营场所地址',
  additional_description TEXT COMMENT '补充说明信息',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  operator_id VARCHAR(50) NOT NULL DEFAULT '数据库管理员',
  log_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '日志记录时间',
  FOREIGN KEY (role_id) REFERENCES roles(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS products (
  id INT UNSIGNED  NOT NULL AUTO_INCREMENT,
  role_id INT UNSIGNED NOT NULL,
  role_type CHAR(20) NOT NULL,
  product_name VARCHAR(50) NOT NULL UNIQUE,
  product_type VARCHAR(20) NOT NULL COMMENT '咸水水，淡水',
  detail_type VARCHAR(8) NOT NULL COMMENT '活鲜，冰鲜，冻品，干货，幼苗，即食产品，水产设备',
  product_status VARCHAR(10) NOT NULL COMMENT '修改中,热售中,审核中',
  image_url VARCHAR(100) COMMENT '主营规格图片',
  video_url VARCHAR(100) COMMENT '主营规格视频',
  price FLOAT (7,2) NOT NULL,
  after_sales_days SMALLINT NOT NULL,
  sales INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '已售(已确认收货的总数订单)',
  descriptions VARCHAR(255) COMMENT '说明',
  mark_as_deleted tinyint(1) NOT NULL DEFAULT '0' COMMENT '标记是否已删除',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_product_name` (`product_name`),
  KEY `idx_product_type` (`product_type`),
  KEY `idx_product_status` (`product_status`),
  KEY `idx_price` (`price`),
  KEY `idx_sales` (`sales`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS specifications (
  id BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
  product_id INT UNSIGNED NOT NULL,
  image_url VARCHAR(100) NOT NULL,
  price FLOAT (7,2) NOT NULL,
  price1 FLOAT (7,2) NOT NULL COMMENT '原价',
  spe_par_1 VARCHAR(10) NOT NULL,
  spe_par_2 VARCHAR(10),
  spe_par_3 VARCHAR(10),
  spe_par_4 VARCHAR(10),
  spe_par_5 VARCHAR(10),
  is_default BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否为默认规格',
  inventory INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '库存数量',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_product_id` (`product_id`),
  KEY `idx_default` (`is_default`),
  KEY `idx_spe_par_1` (`spe_par_1`),
  KEY `idx_spe_par_2` (`spe_par_2`),
  KEY `idx_spe_par_3` (`spe_par_3`),
  KEY `idx_spe_par_4` (`spe_par_4`),
  KEY `idx_spe_par_5` (`spe_par_5`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS middle_lab (
  id BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
  product_id INT UNSIGNED NOT NULL,
  spe_par_1_name VARCHAR(10) NOT NULL,
  spe_par_2_name VARCHAR(10),
  spe_par_3_name VARCHAR(10),
  spe_par_4_name VARCHAR(10),
  spe_par_5_name VARCHAR(10),
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_product_id` (`product_id`),
  KEY `idx_spe_par_1_name` (`spe_par_1_name`),
  KEY `idx_spe_par_2_name` (`spe_par_2_name`),
  KEY `idx_spe_par_3_name` (`spe_par_3_name`),
  KEY `idx_spe_par_4_name` (`spe_par_4_name`),
  KEY `idx_spe_par_5_name` (`spe_par_5_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS product_detail_snapshots (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    operator VARCHAR(100) NOT NULL,
    role_id BIGINT NULL,
    event_action VARCHAR(32) NOT NULL COMMENT '取值集合: create, update, delete, publish, unpublish, 
    price_change, inventory_change, spec_add, spec_update, spec_remove, image_add, image_remove, set_default_spec, middle_lab_update',
    snapshot_hash VARCHAR(64) NULL,
    snapshot_json LONGTEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    pinned TINYINT(1) NOT NULL DEFAULT 0,
    usage_count INT NOT NULL DEFAULT 0
);

-- Indexes for efficient queries
CREATE INDEX idx_snapshots_product_created ON product_detail_snapshots (product_id, created_at);
CREATE INDEX idx_snapshots_product ON product_detail_snapshots (product_id);
CREATE INDEX idx_snapshots_product_id_id ON product_detail_snapshots (product_id, id);

CREATE TABLE IF NOT EXISTS product_detail_image (
  id BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
  product_id INT UNSIGNED NOT NULL,
  media_id BIGINT NOT NULL,
  sort_index INT NOT NULL,
  image_url VARCHAR(100) NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_product_id` (`product_id`),
  KEY `idx_sort_index` (`sort_index`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS orders (
  id BIGINT UNSIGNED  NOT NULL,
  produc_snapshot_id INT NOT NULL,
  quantity SMALLINT NOT NULL,
  image_url VARCHAR(100) NOT NULL,
  product_name VARCHAR(50) NOT NULL,
  receiving_address_id BIGINT NOT NULL,
  shipping_address_id BIGINT NOT NULL,
  selected_specification VARCHAR(110) NOT NULL COMMENT '已选规格',
  seller_id INT NOT NULL,
  buyer_id INT NOT NULL,
  purchase_way VARCHAR(5) NOT NULL COMMENT '购买方式（单独购买/拼团）', 
  order_status VARCHAR(4) NOT NULL COMMENT '订单状态：待付款、团购中、待发货、待收货（已签收、待取件、派件中、运输中、其他）、已完成、已退款/退货',
  peyment_way VARCHAR(6) COMMENT '支付方式（微信支付等）',
  logistics_company VARCHAR(10) COMMENT '物流公司',
  tracking_number VARCHAR(10) COMMENT '物流单号',
  logistics_status VARCHAR(10) COMMENT '物流状态',
  order_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间（支付前，生成订单的时间）',
  payment_time DATETIME COMMENT '支付时间',
  fill_up_time DATETIME COMMENT '拼满时间，订单状态变为待发货的时间',
  deliver_time DATETIME COMMENT '发货时间',
  amount_order FLOAT(9,2) COMMENT '订单金额',
  amount_paid FLOAT(9,2) COMMENT '实付金额',
  PRIMARY KEY (`id`),
  KEY `idx_seller_id` (`seller_id`),
  KEY `idx_buyer_id` (`buyer_id`),
  KEY `idx_order_status` (`order_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS addresses (
  id BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
  role_id INT NOT NULL,
  is_receiving_address TINYINT(1) NOT NULL,
  is_default TINYINT(1) NOT NULL,
  district VARCHAR(20) COMMENT '行政区域',
  address_detail VARCHAR(40) NOT NULL COMMENT '详细地址，街道，小区，村，门牌号等',
  full_name VARCHAR(10) COMMENT '收货或者发货人姓名',
  phone_num VARCHAR(20) COMMENT '手机号码',
  PRIMARY KEY (`id`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_role_receiving_default` (`role_id`, `is_receiving_address`, `is_default`),
  KEY `idx_phone_num` (`phone_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS wallets (
  id BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
  role_id INT NOT NULL,
  withdrawable_amount FLOAT(9,2) NOT NULL DEFAULT 0 COMMENT '可提现',
  amount_total FLOAT(9,2) NOT NULL DEFAULT 0 COMMENT '总资金',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_role_id` (`role_id`),
  KEY `withdrawable_amount` (`withdrawable_amount`),
  KEY `amount_total` (`amount_total`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS wallet_details(
  id BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
  role_id INT NOT NULL,
  title VARCHAR(20) NOT NULL COMMENT '明细标题:提现到微信零钱，支付(用途），提现服务费，分享商品收益，货款-来自平台，钱包充值-来自（某平台）',
  amount FLOAT(9,2) NOT NULL  COMMENT '单条明细金额',
  detail_type VARCHAR(2) NOT NULL COMMENT '支出，收入',
  withdrawable_amount FLOAT(9,2) NOT NULL DEFAULT 0 COMMENT '可提现余额',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_role_id` (`role_id`),
  KEY `create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

