-- 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
-- 悦居 · 全国租房平台 数据库结构（H2 MySQL 兼容模式 / MySQL 8 通用）
CREATE TABLE IF NOT EXISTS city (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(40) NOT NULL,
    pinyin VARCHAR(40),
    province VARCHAR(40),
    region VARCHAR(20),
    tier VARCHAR(10),
    lat DECIMAL(10,6),
    lng DECIMAL(10,6),
    districts VARCHAR(500),
    hot TINYINT DEFAULT 0,
    cover_img VARCHAR(255),
    intro VARCHAR(500),
    status TINYINT DEFAULT 1,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS admin (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    real_name VARCHAR(50),
    phone VARCHAR(20),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS tenant_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(50),
    email VARCHAR(100),
    phone VARCHAR(20),
    avatar VARCHAR(255),
    status TINYINT DEFAULT 1,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS house_type (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    type_name VARCHAR(50) NOT NULL UNIQUE,
    remark VARCHAR(200)
);

CREATE TABLE IF NOT EXISTS house (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    type_id BIGINT NOT NULL,
    community_id BIGINT,
    agent_id BIGINT,
    title VARCHAR(120) NOT NULL,
    subtitle VARCHAR(180),
    city_code VARCHAR(20) DEFAULT 'dalian',
    district VARCHAR(40) NOT NULL,
    street VARCHAR(60),
    address VARCHAR(200),
    layout VARCHAR(30),
    room_count INT DEFAULT 1,
    hall_count INT DEFAULT 1,
    area DECIMAL(8,1) DEFAULT 0,
    floor INT,
    total_floor INT,
    orientation VARCHAR(20),
    decoration VARCHAR(20),
    monthly_rent INT NOT NULL,
    deposit_rule VARCHAR(30),
    service_fee INT DEFAULT 0,
    metro_line VARCHAR(30),
    metro_station VARCHAR(50),
    metro_distance INT DEFAULT 0,
    tags VARCHAR(255),
    cover_img VARCHAR(255),
    gallery VARCHAR(1000),
    intro TEXT,
    highlights VARCHAR(500),
    lat DECIMAL(10,6),
    lng DECIMAL(10,6),
    elevator TINYINT DEFAULT 1,
    view_count INT DEFAULT 0,
    available_date DATE,
    status TINYINT DEFAULT 1,
    featured TINYINT DEFAULT 0,
    publish_time DATE,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS favorite (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    house_id BIGINT NOT NULL,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, house_id)
);

CREATE TABLE IF NOT EXISTS viewing_appointment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    house_id BIGINT NOT NULL,
    name VARCHAR(40) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    visit_date DATE NOT NULL,
    time_slot VARCHAR(20),
    status TINYINT DEFAULT 1,
    remark VARCHAR(500),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS rent_order (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(40) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    house_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    months INT DEFAULT 1,
    monthly_rent INT NOT NULL,
    deposit_amount INT DEFAULT 0,
    total_amount INT NOT NULL,
    status TINYINT DEFAULT 1,
    remark VARCHAR(500),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS house_comment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    house_id BIGINT NOT NULL,
    content VARCHAR(1000) NOT NULL,
    score TINYINT DEFAULT 5,
    is_show TINYINT DEFAULT 1,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS rental_demand (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    demand_type VARCHAR(20),
    district VARCHAR(40),
    layout VARCHAR(30),
    budget_min INT,
    budget_max INT,
    move_in_date DATE,
    contact VARCHAR(40),
    phone VARCHAR(20),
    remark VARCHAR(500),
    status TINYINT DEFAULT 1,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS operation_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admin_id BIGINT,
    module VARCHAR(50),
    action VARCHAR(100),
    target_id VARCHAR(50),
    detail VARCHAR(500),
    client_ip VARCHAR(50),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS ai_run (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    feature VARCHAR(40) NOT NULL,
    model VARCHAR(80),
    prompt_version VARCHAR(20),
    input_digest VARCHAR(64),
    output_digest VARCHAR(64),
    prompt_tokens INT DEFAULT 0,
    completion_tokens INT DEFAULT 0,
    total_tokens INT DEFAULT 0,
    latency_ms INT DEFAULT 0,
    status VARCHAR(20),
    trace_json TEXT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS ai_knowledge_chunk (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doc_title VARCHAR(120),
    section VARCHAR(120),
    content TEXT,
    keywords VARCHAR(255),
    token_count INT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS ai_contract_review (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    filename VARCHAR(200),
    risk_score INT,
    finding_count INT,
    summary VARCHAR(1000),
    result_json TEXT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS poi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(60) NOT NULL,
    type VARCHAR(20),
    city_code VARCHAR(20) DEFAULT 'dalian',
    district VARCHAR(40),
    lat DECIMAL(10,6),
    lng DECIMAL(10,6),
    remark VARCHAR(200)
);

CREATE TABLE IF NOT EXISTS community (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(60) NOT NULL UNIQUE,
    city_code VARCHAR(20) DEFAULT 'dalian',
    district VARCHAR(40) NOT NULL,
    area VARCHAR(60),
    address VARCHAR(200),
    build_year INT,
    building_count INT,
    household_count INT,
    green_rate DECIMAL(4,1),
    parking_rate DECIMAL(4,1),
    property_fee DECIMAL(5,2),
    developer VARCHAR(100),
    property_company VARCHAR(100),
    avg_unit_price INT,
    rent_avg INT,
    metro_line VARCHAR(30),
    metro_station VARCHAR(50),
    metro_distance INT,
    tags VARCHAR(255),
    cover_img VARCHAR(255),
    intro TEXT,
    lat DECIMAL(10,6),
    lng DECIMAL(10,6),
    status TINYINT DEFAULT 1,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS banner (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    subtitle VARCHAR(200),
    image_url VARCHAR(255),
    link_url VARCHAR(255),
    city_code VARCHAR(20) DEFAULT '',
    sort INT DEFAULT 0,
    status TINYINT DEFAULT 1,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS agent (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(40) NOT NULL,
    phone VARCHAR(20),
    agency VARCHAR(80),
    title VARCHAR(40),
    city_code VARCHAR(20) DEFAULT 'dalian',
    district VARCHAR(40),
    years INT DEFAULT 1,
    deals INT DEFAULT 0,
    rating DECIMAL(3,1) DEFAULT 5.0,
    tags VARCHAR(255),
    intro VARCHAR(500),
    status TINYINT DEFAULT 1,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS article (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    category VARCHAR(30) NOT NULL,
    city_code VARCHAR(20) DEFAULT 'dalian',
    cover_img VARCHAR(255),
    summary VARCHAR(500),
    content TEXT,
    author VARCHAR(40),
    views INT DEFAULT 0,
    tags VARCHAR(255),
    publish_time DATE,
    status TINYINT DEFAULT 1,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS market_stat (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    city_code VARCHAR(20) DEFAULT 'dalian',
    district VARCHAR(40) NOT NULL,
    month VARCHAR(7) NOT NULL,
    avg_unit_price INT,
    rent_avg INT,
    listing_count INT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (district, month)
);

CREATE TABLE IF NOT EXISTS seed_meta (
    seed_key VARCHAR(40) PRIMARY KEY,
    applied_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
