-- One database per service: no service reads another's tables.
CREATE DATABASE categories;
CREATE DATABASE listings;
CREATE DATABASE orders;
CREATE DATABASE subscriptions;
CREATE DATABASE reviews;
CREATE DATABASE complaints;

GRANT ALL ON categories.* TO 'marketplace'@'%';
GRANT ALL ON listings.* TO 'marketplace'@'%';
GRANT ALL ON orders.* TO 'marketplace'@'%';
GRANT ALL ON subscriptions.* TO 'marketplace'@'%';
GRANT ALL ON reviews.* TO 'marketplace'@'%';
GRANT ALL ON complaints.* TO 'marketplace'@'%';
