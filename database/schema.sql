-- MySQL 8. Run against a new, explicitly selected database. No DROP statements.
SET NAMES utf8mb4;
CREATE TABLE sys_user (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(32) NOT NULL UNIQUE,
 password_hash VARCHAR(100) NOT NULL, display_name VARCHAR(40) NOT NULL,
 role VARCHAR(20) NOT NULL, enabled BOOLEAN NOT NULL DEFAULT TRUE, token_version INT NOT NULL DEFAULT 0,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK(role IN ('STUDENT','LIBRARIAN','ADMIN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE book_category(id BIGINT PRIMARY KEY AUTO_INCREMENT,name VARCHAR(40) NOT NULL UNIQUE) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE book (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, category_id BIGINT NOT NULL, isbn VARCHAR(20) NOT NULL UNIQUE,
 title VARCHAR(150) NOT NULL, author VARCHAR(80) NOT NULL, publisher VARCHAR(80) NOT NULL,
 edition VARCHAR(40) NOT NULL, kind VARCHAR(20) NOT NULL, price DECIMAL(7,2) NOT NULL,
 description VARCHAR(1000), enabled BOOLEAN NOT NULL DEFAULT TRUE,
 FOREIGN KEY(category_id) REFERENCES book_category(id), CHECK(kind IN ('TEXTBOOK','GENERAL')), CHECK(price>=0),
 INDEX idx_book_filter(kind,enabled,category_id), INDEX idx_book_title(title)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE book_copy (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, book_id BIGINT NOT NULL, barcode VARCHAR(40) NOT NULL UNIQUE,
 location VARCHAR(80) NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
 FOREIGN KEY(book_id) REFERENCES book(id), CHECK(status IN ('AVAILABLE','RESERVED','ON_LOAN','REPAIR','LOST','RETIRED')),
 INDEX idx_copy_allocate(book_id,status,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE course(id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(30) NOT NULL UNIQUE,name VARCHAR(80) NOT NULL,major VARCHAR(80) NOT NULL,semester VARCHAR(30) NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE course_book(id BIGINT PRIMARY KEY AUTO_INCREMENT,course_id BIGINT NOT NULL,book_id BIGINT NOT NULL,
 FOREIGN KEY(course_id) REFERENCES course(id),FOREIGN KEY(book_id) REFERENCES book(id),UNIQUE uk_course_book(course_id,book_id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE reservation (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,user_id BIGINT NOT NULL,book_id BIGINT NOT NULL,copy_id BIGINT,
 status VARCHAR(20) NOT NULL, request_key VARCHAR(64) NOT NULL,note VARCHAR(300),pickup_deadline DATETIME,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 active_book BIGINT GENERATED ALWAYS AS (CASE WHEN status IN ('PENDING','READY','BORROWED','LOST_PENDING') THEN book_id ELSE NULL END) STORED,
 active_copy BIGINT GENERATED ALWAYS AS (CASE WHEN status IN ('READY','BORROWED','LOST_PENDING') THEN copy_id ELSE NULL END) STORED,
 FOREIGN KEY(user_id) REFERENCES sys_user(id),FOREIGN KEY(book_id) REFERENCES book(id),FOREIGN KEY(copy_id) REFERENCES book_copy(id),
 UNIQUE uk_request(user_id,request_key),UNIQUE uk_user_active_book(user_id,active_book),UNIQUE uk_active_copy(active_copy),
 CHECK(status IN ('PENDING','READY','BORROWED','RETURNED','ARCHIVED','REJECTED','CANCELLED','EXPIRED','LOST_PENDING')),
 INDEX idx_reservation_owner(user_id,status,created_at),INDEX idx_reservation_expire(status,pickup_deadline)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE borrow_record (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,reservation_id BIGINT NOT NULL UNIQUE,copy_id BIGINT NOT NULL,user_id BIGINT NOT NULL,
 borrowed_at DATETIME NOT NULL,due_at DATETIME NOT NULL,returned_at DATETIME,
 FOREIGN KEY(reservation_id) REFERENCES reservation(id),FOREIGN KEY(copy_id) REFERENCES book_copy(id),FOREIGN KEY(user_id) REFERENCES sys_user(id),
 CHECK(due_at>borrowed_at),INDEX idx_borrow_due(returned_at,due_at),INDEX idx_borrow_period(borrowed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE incident_record (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,reservation_id BIGINT NOT NULL,type VARCHAR(20) NOT NULL,status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
 amount DECIMAL(9,2) NOT NULL,reason VARCHAR(300) NOT NULL,handler_id BIGINT,resolution VARCHAR(300),
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,resolved_at DATETIME,
 FOREIGN KEY(reservation_id) REFERENCES reservation(id),FOREIGN KEY(handler_id) REFERENCES sys_user(id),
 UNIQUE uk_incident_type(reservation_id,type),CHECK(type IN ('OVERDUE','LOST','DAMAGE')),CHECK(status IN ('OPEN','RESOLVED')),CHECK(amount>=0),
 INDEX idx_incident_status(status,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE status_log (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,reservation_id BIGINT NOT NULL,from_status VARCHAR(20),to_status VARCHAR(20) NOT NULL,
 operator_id BIGINT,remark VARCHAR(300) NOT NULL,created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(reservation_id) REFERENCES reservation(id),FOREIGN KEY(operator_id) REFERENCES sys_user(id),INDEX idx_timeline(reservation_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE operation_log (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,operator_id BIGINT,action VARCHAR(40) NOT NULL,target_type VARCHAR(40) NOT NULL,target_id BIGINT,
 remark VARCHAR(300) NOT NULL,created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(operator_id) REFERENCES sys_user(id),INDEX idx_operation(created_at,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
