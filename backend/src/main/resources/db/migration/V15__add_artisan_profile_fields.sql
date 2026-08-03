-- Artisan (seller) profile fields
alter table users add column store_name varchar(100);
alter table users add column bio varchar(1000);
alter table users add column profile_picture varchar(255);
alter table users add column location varchar(150);
