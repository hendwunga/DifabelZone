CREATE TABLE roles (
    role_id SERIAL PRIMARY KEY,
    role_name VARCHAR(20)
);

CREATE TABLE users (
    user_id BIGSERIAL PRIMARY KEY,
    username VARCHAR(20) NOT NULL,
    email VARCHAR(50) NOT NULL,
    password VARCHAR(120) NOT NULL,
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE user_role (
    user_id BIGINT NOT NULL,
    role_id INT NOT NULL,
    CONSTRAINT pk_user_role PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES roles(role_id)
);

CREATE TABLE categories (
    category_id BIGSERIAL PRIMARY KEY,
    category_name VARCHAR(255) NOT NULL
);

CREATE TABLE product (
    product_id BIGSERIAL PRIMARY KEY,
    product_name VARCHAR(255) NOT NULL,
    image VARCHAR(255),
    description TEXT NOT NULL,
    quantity INT,
    price DECIMAL(38,2) NOT NULL,
    discount DECIMAL(38,2) NOT NULL,
    special_price DECIMAL(38,2) NOT NULL,
    category_id BIGINT,
    seller_id BIGINT,
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES categories(category_id),
    CONSTRAINT fk_product_seller FOREIGN KEY (seller_id) REFERENCES users(user_id)
);

CREATE TABLE product_images (
    image_id BIGSERIAL PRIMARY KEY,
    image_name VARCHAR(255),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    product_id BIGINT,
    CONSTRAINT fk_product_images_product FOREIGN KEY (product_id) REFERENCES product(product_id)
);

CREATE TABLE addresses (
    address_id BIGSERIAL PRIMARY KEY,
    street VARCHAR(255) NOT NULL,
    building_name VARCHAR(255) NOT NULL,
    village VARCHAR(255) NOT NULL,
    subdistrict VARCHAR(255) NOT NULL,
    city VARCHAR(255) NOT NULL,
    province VARCHAR(255) NOT NULL,
    pincode VARCHAR(255) NOT NULL,
    user_id BIGINT,
    CONSTRAINT fk_addresses_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE carts (
    cart_id BIGSERIAL PRIMARY KEY,
    total_price DECIMAL(38,2) DEFAULT 0,
    user_id BIGINT,
    CONSTRAINT fk_carts_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE cart_items (
    cart_item_id BIGSERIAL PRIMARY KEY,
    quantity INT,
    discount DECIMAL(38,2),
    product_price DECIMAL(38,2),
    cart_id BIGINT,
    product_id BIGINT,
    CONSTRAINT fk_cart_items_cart FOREIGN KEY (cart_id) REFERENCES carts(cart_id),
    CONSTRAINT fk_cart_items_product FOREIGN KEY (product_id) REFERENCES product(product_id)
);

CREATE TABLE payments (
    payment_id BIGSERIAL PRIMARY KEY,
    payment_method VARCHAR(255) NOT NULL,
    pg_payment_id VARCHAR(255),
    pg_status VARCHAR(255),
    pg_response_message VARCHAR(255),
    pg_name VARCHAR(255)
);

CREATE TABLE orders (
    order_id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    order_date DATE,
    total_amount DECIMAL(38,2),
    order_status VARCHAR(30),
    address_id BIGINT,
    payment_id BIGINT,
    CONSTRAINT fk_orders_address FOREIGN KEY (address_id) REFERENCES addresses(address_id),
    CONSTRAINT fk_orders_payment FOREIGN KEY (payment_id) REFERENCES payments(payment_id)
);

CREATE TABLE order_items (
    order_item_id BIGSERIAL PRIMARY KEY,
    quantity INT,
    discount DECIMAL(38,2),
    ordered_product_price DECIMAL(38,2),
    order_id BIGINT,
    product_id BIGINT,
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(order_id),
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES product(product_id)
);

CREATE TABLE order_status_history (
    id BIGSERIAL PRIMARY KEY,
    status VARCHAR(30),
    note VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    order_id BIGINT,
    CONSTRAINT fk_order_status_history_order FOREIGN KEY (order_id) REFERENCES orders(order_id)
);

CREATE TABLE reviews (
    review_id BIGSERIAL PRIMARY KEY,
    rating INT NOT NULL,
    comment TEXT NOT NULL,
    product_id BIGINT,
    user_id BIGINT,
    CONSTRAINT fk_reviews_product FOREIGN KEY (product_id) REFERENCES product(product_id),
    CONSTRAINT fk_reviews_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE coupons (
    coupon_id BIGSERIAL PRIMARY KEY,
    code VARCHAR(255) NOT NULL UNIQUE,
    discount_percent DOUBLE PRECISION,
    max_discount DOUBLE PRECISION,
    min_purchase DOUBLE PRECISION,
    expires_at DATE NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE flash_sales (
    flash_sale_id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255),
    discount_percent DOUBLE PRECISION,
    starts_at TIMESTAMP NOT NULL,
    ends_at TIMESTAMP NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    product_id BIGINT,
    CONSTRAINT fk_flash_sales_product FOREIGN KEY (product_id) REFERENCES product(product_id)
);

CREATE TABLE wishlists (
    wishlist_id BIGSERIAL PRIMARY KEY,
    user_id BIGINT UNIQUE,
    CONSTRAINT fk_wishlists_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE wishlist_items (
    wishlist_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    CONSTRAINT pk_wishlist_items PRIMARY KEY (wishlist_id, product_id),
    CONSTRAINT fk_wishlist_items_wishlist FOREIGN KEY (wishlist_id) REFERENCES wishlists(wishlist_id),
    CONSTRAINT fk_wishlist_items_product FOREIGN KEY (product_id) REFERENCES product(product_id)
);

CREATE TABLE notifications (
    notification_id BIGSERIAL PRIMARY KEY,
    message VARCHAR(255) NOT NULL,
    type VARCHAR(255),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    user_id BIGINT,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE messages (
    message_id BIGSERIAL PRIMARY KEY,
    content TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    sender_id BIGINT,
    receiver_id BIGINT,
    product_id BIGINT,
    CONSTRAINT fk_messages_sender FOREIGN KEY (sender_id) REFERENCES users(user_id),
    CONSTRAINT fk_messages_receiver FOREIGN KEY (receiver_id) REFERENCES users(user_id),
    CONSTRAINT fk_messages_product FOREIGN KEY (product_id) REFERENCES product(product_id)
);

CREATE TABLE refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    token VARCHAR(255) NOT NULL UNIQUE,
    expiry_date TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    user_id BIGINT NOT NULL,
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);
