-- noinspection SqlWithoutWhereForFile
-- Shiny-Shop: a realistic demo dataset (6 microservices, main + feature branches,
-- environments, servers and deployments). Generated, not used by the unit tests.
-- Load: docker exec -i build_bruh_db psql -U build_bruh -d build_bruh < src/test/resources/shiny-shop-testdata.sql

-- the Team the demo data belongs to: every core row carries its id as team_id
insert into team (id, provider, provider_id, login, avatar_url, created_at)
values (9001, 'demo', 1, 'shiny-shop', null, now())
on conflict do nothing;

delete
from deployed_builds;
delete
from deployment;
delete
from server;
delete
from build_template;
delete
from build_set_template;
delete
from build_number;
delete
from build;
delete
from branch;
delete
from project;

-- projects and branches
INSERT INTO project (id, name, active, team_id)
VALUES
       (1, 'shiny-shop-storefront', true, 9001),
       (2, 'shiny-shop-offerservice', true, 9001),
       (3, 'shiny-shop-cart', true, 9001),
       (4, 'shiny-shop-checkout', true, 9001),
       (5, 'shiny-shop-payment', true, 9001),
       (6, 'shiny-shop-customer', true, 9001);

INSERT INTO branch (id, name, project_id, active, team_id)
VALUES
       (1, 'main', 1, true, 9001),
       (2, 'feature/SHOP-142-bundle-discounts', 1, true, 9001),
       (3, 'feature/SHOP-161-guest-checkout', 1, true, 9001),
       (4, 'feature/SHOP-163-dark-mode', 1, true, 9001),
       (5, 'feature/SHOP-128-product-image-zoom', 1, false, 9001),
       (6, 'main', 2, true, 9001),
       (7, 'feature/SHOP-142-bundle-discounts', 2, true, 9001),
       (8, 'feature/SHOP-157-flash-sale-countdown', 2, true, 9001),
       (9, 'feature/SHOP-118-percentage-coupons', 2, false, 9001),
       (10, 'main', 3, true, 9001),
       (11, 'feature/SHOP-153-save-for-later', 3, true, 9001),
       (12, 'feature/SHOP-131-cart-persistence', 3, false, 9001),
       (13, 'main', 4, true, 9001),
       (14, 'feature/SHOP-161-guest-checkout', 4, true, 9001),
       (15, 'feature/SHOP-149-address-autocomplete', 4, true, 9001),
       (16, 'feature/SHOP-120-one-page-checkout', 4, false, 9001),
       (17, 'main', 5, true, 9001),
       (18, 'feature/SHOP-160-apple-pay', 5, true, 9001),
       (19, 'feature/SHOP-166-paypal-refunds', 5, true, 9001),
       (20, 'bugfix/SHOP-171-3ds-timeout', 5, true, 9001),
       (21, 'main', 6, true, 9001),
       (22, 'feature/SHOP-145-wishlist', 6, true, 9001),
       (23, 'feature/SHOP-158-gdpr-data-export', 6, true, 9001),
       (24, 'feature/SHOP-109-social-login', 6, false, 9001);

-- build counters (latest build number per project/branch)
INSERT INTO build_number (id, branch, number, project, team_id)
VALUES
       (1, 'main', 48, 'shiny-shop-storefront', 9001),
       (2, 'feature/SHOP-142-bundle-discounts', 9, 'shiny-shop-storefront', 9001),
       (3, 'feature/SHOP-161-guest-checkout', 12, 'shiny-shop-storefront', 9001),
       (4, 'feature/SHOP-163-dark-mode', 5, 'shiny-shop-storefront', 9001),
       (5, 'feature/SHOP-128-product-image-zoom', 7, 'shiny-shop-storefront', 9001),
       (6, 'main', 36, 'shiny-shop-offerservice', 9001),
       (7, 'feature/SHOP-142-bundle-discounts', 11, 'shiny-shop-offerservice', 9001),
       (8, 'feature/SHOP-157-flash-sale-countdown', 6, 'shiny-shop-offerservice', 9001),
       (9, 'feature/SHOP-118-percentage-coupons', 8, 'shiny-shop-offerservice', 9001),
       (10, 'main', 29, 'shiny-shop-cart', 9001),
       (11, 'feature/SHOP-153-save-for-later', 8, 'shiny-shop-cart', 9001),
       (12, 'feature/SHOP-131-cart-persistence', 10, 'shiny-shop-cart', 9001),
       (13, 'main', 41, 'shiny-shop-checkout', 9001),
       (14, 'feature/SHOP-161-guest-checkout', 14, 'shiny-shop-checkout', 9001),
       (15, 'feature/SHOP-149-address-autocomplete', 4, 'shiny-shop-checkout', 9001),
       (16, 'feature/SHOP-120-one-page-checkout', 9, 'shiny-shop-checkout', 9001),
       (17, 'main', 33, 'shiny-shop-payment', 9001),
       (18, 'feature/SHOP-160-apple-pay', 7, 'shiny-shop-payment', 9001),
       (19, 'feature/SHOP-166-paypal-refunds', 3, 'shiny-shop-payment', 9001),
       (20, 'bugfix/SHOP-171-3ds-timeout', 2, 'shiny-shop-payment', 9001),
       (21, 'main', 25, 'shiny-shop-customer', 9001),
       (22, 'feature/SHOP-145-wishlist', 6, 'shiny-shop-customer', 9001),
       (23, 'feature/SHOP-158-gdpr-data-export', 5, 'shiny-shop-customer', 9001),
       (24, 'feature/SHOP-109-social-login', 11, 'shiny-shop-customer', 9001);

INSERT INTO build (id, branch, build_number, project, team_id)
VALUES
       (1, 'main', 1, 'shiny-shop-storefront', 9001),
       (2, 'main', 2, 'shiny-shop-storefront', 9001),
       (3, 'main', 3, 'shiny-shop-storefront', 9001),
       (4, 'main', 4, 'shiny-shop-storefront', 9001),
       (5, 'main', 5, 'shiny-shop-storefront', 9001),
       (6, 'main', 6, 'shiny-shop-storefront', 9001),
       (7, 'main', 7, 'shiny-shop-storefront', 9001),
       (8, 'main', 8, 'shiny-shop-storefront', 9001),
       (9, 'main', 9, 'shiny-shop-storefront', 9001),
       (10, 'main', 10, 'shiny-shop-storefront', 9001),
       (11, 'main', 11, 'shiny-shop-storefront', 9001),
       (12, 'main', 12, 'shiny-shop-storefront', 9001),
       (13, 'main', 13, 'shiny-shop-storefront', 9001),
       (14, 'main', 14, 'shiny-shop-storefront', 9001),
       (15, 'main', 15, 'shiny-shop-storefront', 9001),
       (16, 'main', 16, 'shiny-shop-storefront', 9001),
       (17, 'main', 17, 'shiny-shop-storefront', 9001),
       (18, 'main', 18, 'shiny-shop-storefront', 9001),
       (19, 'main', 19, 'shiny-shop-storefront', 9001),
       (20, 'main', 20, 'shiny-shop-storefront', 9001),
       (21, 'main', 21, 'shiny-shop-storefront', 9001),
       (22, 'main', 22, 'shiny-shop-storefront', 9001),
       (23, 'main', 23, 'shiny-shop-storefront', 9001),
       (24, 'main', 24, 'shiny-shop-storefront', 9001),
       (25, 'main', 25, 'shiny-shop-storefront', 9001),
       (26, 'main', 26, 'shiny-shop-storefront', 9001),
       (27, 'main', 27, 'shiny-shop-storefront', 9001),
       (28, 'main', 28, 'shiny-shop-storefront', 9001),
       (29, 'main', 29, 'shiny-shop-storefront', 9001),
       (30, 'main', 30, 'shiny-shop-storefront', 9001),
       (31, 'main', 31, 'shiny-shop-storefront', 9001),
       (32, 'main', 32, 'shiny-shop-storefront', 9001),
       (33, 'main', 33, 'shiny-shop-storefront', 9001),
       (34, 'main', 34, 'shiny-shop-storefront', 9001),
       (35, 'main', 35, 'shiny-shop-storefront', 9001),
       (36, 'main', 36, 'shiny-shop-storefront', 9001),
       (37, 'main', 37, 'shiny-shop-storefront', 9001),
       (38, 'main', 38, 'shiny-shop-storefront', 9001),
       (39, 'main', 39, 'shiny-shop-storefront', 9001),
       (40, 'main', 40, 'shiny-shop-storefront', 9001),
       (41, 'main', 41, 'shiny-shop-storefront', 9001),
       (42, 'main', 42, 'shiny-shop-storefront', 9001),
       (43, 'main', 43, 'shiny-shop-storefront', 9001),
       (44, 'main', 44, 'shiny-shop-storefront', 9001),
       (45, 'main', 45, 'shiny-shop-storefront', 9001),
       (46, 'main', 46, 'shiny-shop-storefront', 9001),
       (47, 'main', 47, 'shiny-shop-storefront', 9001),
       (48, 'main', 48, 'shiny-shop-storefront', 9001),
       (49, 'feature/SHOP-142-bundle-discounts', 1, 'shiny-shop-storefront', 9001),
       (50, 'feature/SHOP-142-bundle-discounts', 2, 'shiny-shop-storefront', 9001),
       (51, 'feature/SHOP-142-bundle-discounts', 3, 'shiny-shop-storefront', 9001),
       (52, 'feature/SHOP-142-bundle-discounts', 4, 'shiny-shop-storefront', 9001),
       (53, 'feature/SHOP-142-bundle-discounts', 5, 'shiny-shop-storefront', 9001),
       (54, 'feature/SHOP-142-bundle-discounts', 6, 'shiny-shop-storefront', 9001),
       (55, 'feature/SHOP-142-bundle-discounts', 7, 'shiny-shop-storefront', 9001),
       (56, 'feature/SHOP-142-bundle-discounts', 8, 'shiny-shop-storefront', 9001),
       (57, 'feature/SHOP-142-bundle-discounts', 9, 'shiny-shop-storefront', 9001),
       (58, 'feature/SHOP-161-guest-checkout', 1, 'shiny-shop-storefront', 9001),
       (59, 'feature/SHOP-161-guest-checkout', 2, 'shiny-shop-storefront', 9001),
       (60, 'feature/SHOP-161-guest-checkout', 3, 'shiny-shop-storefront', 9001),
       (61, 'feature/SHOP-161-guest-checkout', 4, 'shiny-shop-storefront', 9001),
       (62, 'feature/SHOP-161-guest-checkout', 5, 'shiny-shop-storefront', 9001),
       (63, 'feature/SHOP-161-guest-checkout', 6, 'shiny-shop-storefront', 9001),
       (64, 'feature/SHOP-161-guest-checkout', 7, 'shiny-shop-storefront', 9001),
       (65, 'feature/SHOP-161-guest-checkout', 8, 'shiny-shop-storefront', 9001),
       (66, 'feature/SHOP-161-guest-checkout', 9, 'shiny-shop-storefront', 9001),
       (67, 'feature/SHOP-161-guest-checkout', 10, 'shiny-shop-storefront', 9001),
       (68, 'feature/SHOP-161-guest-checkout', 11, 'shiny-shop-storefront', 9001),
       (69, 'feature/SHOP-161-guest-checkout', 12, 'shiny-shop-storefront', 9001),
       (70, 'feature/SHOP-163-dark-mode', 1, 'shiny-shop-storefront', 9001),
       (71, 'feature/SHOP-163-dark-mode', 2, 'shiny-shop-storefront', 9001),
       (72, 'feature/SHOP-163-dark-mode', 3, 'shiny-shop-storefront', 9001),
       (73, 'feature/SHOP-163-dark-mode', 4, 'shiny-shop-storefront', 9001),
       (74, 'feature/SHOP-163-dark-mode', 5, 'shiny-shop-storefront', 9001),
       (75, 'feature/SHOP-128-product-image-zoom', 1, 'shiny-shop-storefront', 9001),
       (76, 'feature/SHOP-128-product-image-zoom', 2, 'shiny-shop-storefront', 9001),
       (77, 'feature/SHOP-128-product-image-zoom', 3, 'shiny-shop-storefront', 9001),
       (78, 'feature/SHOP-128-product-image-zoom', 4, 'shiny-shop-storefront', 9001),
       (79, 'feature/SHOP-128-product-image-zoom', 5, 'shiny-shop-storefront', 9001),
       (80, 'feature/SHOP-128-product-image-zoom', 6, 'shiny-shop-storefront', 9001),
       (81, 'feature/SHOP-128-product-image-zoom', 7, 'shiny-shop-storefront', 9001),
       (82, 'main', 1, 'shiny-shop-offerservice', 9001),
       (83, 'main', 2, 'shiny-shop-offerservice', 9001),
       (84, 'main', 3, 'shiny-shop-offerservice', 9001),
       (85, 'main', 4, 'shiny-shop-offerservice', 9001),
       (86, 'main', 5, 'shiny-shop-offerservice', 9001),
       (87, 'main', 6, 'shiny-shop-offerservice', 9001),
       (88, 'main', 7, 'shiny-shop-offerservice', 9001),
       (89, 'main', 8, 'shiny-shop-offerservice', 9001),
       (90, 'main', 9, 'shiny-shop-offerservice', 9001),
       (91, 'main', 10, 'shiny-shop-offerservice', 9001),
       (92, 'main', 11, 'shiny-shop-offerservice', 9001),
       (93, 'main', 12, 'shiny-shop-offerservice', 9001),
       (94, 'main', 13, 'shiny-shop-offerservice', 9001),
       (95, 'main', 14, 'shiny-shop-offerservice', 9001),
       (96, 'main', 15, 'shiny-shop-offerservice', 9001),
       (97, 'main', 16, 'shiny-shop-offerservice', 9001),
       (98, 'main', 17, 'shiny-shop-offerservice', 9001),
       (99, 'main', 18, 'shiny-shop-offerservice', 9001),
       (100, 'main', 19, 'shiny-shop-offerservice', 9001),
       (101, 'main', 20, 'shiny-shop-offerservice', 9001),
       (102, 'main', 21, 'shiny-shop-offerservice', 9001),
       (103, 'main', 22, 'shiny-shop-offerservice', 9001),
       (104, 'main', 23, 'shiny-shop-offerservice', 9001),
       (105, 'main', 24, 'shiny-shop-offerservice', 9001),
       (106, 'main', 25, 'shiny-shop-offerservice', 9001),
       (107, 'main', 26, 'shiny-shop-offerservice', 9001),
       (108, 'main', 27, 'shiny-shop-offerservice', 9001),
       (109, 'main', 28, 'shiny-shop-offerservice', 9001),
       (110, 'main', 29, 'shiny-shop-offerservice', 9001),
       (111, 'main', 30, 'shiny-shop-offerservice', 9001),
       (112, 'main', 31, 'shiny-shop-offerservice', 9001),
       (113, 'main', 32, 'shiny-shop-offerservice', 9001),
       (114, 'main', 33, 'shiny-shop-offerservice', 9001),
       (115, 'main', 34, 'shiny-shop-offerservice', 9001),
       (116, 'main', 35, 'shiny-shop-offerservice', 9001),
       (117, 'main', 36, 'shiny-shop-offerservice', 9001),
       (118, 'feature/SHOP-142-bundle-discounts', 1, 'shiny-shop-offerservice', 9001),
       (119, 'feature/SHOP-142-bundle-discounts', 2, 'shiny-shop-offerservice', 9001),
       (120, 'feature/SHOP-142-bundle-discounts', 3, 'shiny-shop-offerservice', 9001),
       (121, 'feature/SHOP-142-bundle-discounts', 4, 'shiny-shop-offerservice', 9001),
       (122, 'feature/SHOP-142-bundle-discounts', 5, 'shiny-shop-offerservice', 9001),
       (123, 'feature/SHOP-142-bundle-discounts', 6, 'shiny-shop-offerservice', 9001),
       (124, 'feature/SHOP-142-bundle-discounts', 7, 'shiny-shop-offerservice', 9001),
       (125, 'feature/SHOP-142-bundle-discounts', 8, 'shiny-shop-offerservice', 9001),
       (126, 'feature/SHOP-142-bundle-discounts', 9, 'shiny-shop-offerservice', 9001),
       (127, 'feature/SHOP-142-bundle-discounts', 10, 'shiny-shop-offerservice', 9001),
       (128, 'feature/SHOP-142-bundle-discounts', 11, 'shiny-shop-offerservice', 9001),
       (129, 'feature/SHOP-157-flash-sale-countdown', 1, 'shiny-shop-offerservice', 9001),
       (130, 'feature/SHOP-157-flash-sale-countdown', 2, 'shiny-shop-offerservice', 9001),
       (131, 'feature/SHOP-157-flash-sale-countdown', 3, 'shiny-shop-offerservice', 9001),
       (132, 'feature/SHOP-157-flash-sale-countdown', 4, 'shiny-shop-offerservice', 9001),
       (133, 'feature/SHOP-157-flash-sale-countdown', 5, 'shiny-shop-offerservice', 9001),
       (134, 'feature/SHOP-157-flash-sale-countdown', 6, 'shiny-shop-offerservice', 9001),
       (135, 'feature/SHOP-118-percentage-coupons', 1, 'shiny-shop-offerservice', 9001),
       (136, 'feature/SHOP-118-percentage-coupons', 2, 'shiny-shop-offerservice', 9001),
       (137, 'feature/SHOP-118-percentage-coupons', 3, 'shiny-shop-offerservice', 9001),
       (138, 'feature/SHOP-118-percentage-coupons', 4, 'shiny-shop-offerservice', 9001),
       (139, 'feature/SHOP-118-percentage-coupons', 5, 'shiny-shop-offerservice', 9001),
       (140, 'feature/SHOP-118-percentage-coupons', 6, 'shiny-shop-offerservice', 9001),
       (141, 'feature/SHOP-118-percentage-coupons', 7, 'shiny-shop-offerservice', 9001),
       (142, 'feature/SHOP-118-percentage-coupons', 8, 'shiny-shop-offerservice', 9001),
       (143, 'main', 1, 'shiny-shop-cart', 9001),
       (144, 'main', 2, 'shiny-shop-cart', 9001),
       (145, 'main', 3, 'shiny-shop-cart', 9001),
       (146, 'main', 4, 'shiny-shop-cart', 9001),
       (147, 'main', 5, 'shiny-shop-cart', 9001),
       (148, 'main', 6, 'shiny-shop-cart', 9001),
       (149, 'main', 7, 'shiny-shop-cart', 9001),
       (150, 'main', 8, 'shiny-shop-cart', 9001),
       (151, 'main', 9, 'shiny-shop-cart', 9001),
       (152, 'main', 10, 'shiny-shop-cart', 9001),
       (153, 'main', 11, 'shiny-shop-cart', 9001),
       (154, 'main', 12, 'shiny-shop-cart', 9001),
       (155, 'main', 13, 'shiny-shop-cart', 9001),
       (156, 'main', 14, 'shiny-shop-cart', 9001),
       (157, 'main', 15, 'shiny-shop-cart', 9001),
       (158, 'main', 16, 'shiny-shop-cart', 9001),
       (159, 'main', 17, 'shiny-shop-cart', 9001),
       (160, 'main', 18, 'shiny-shop-cart', 9001),
       (161, 'main', 19, 'shiny-shop-cart', 9001),
       (162, 'main', 20, 'shiny-shop-cart', 9001),
       (163, 'main', 21, 'shiny-shop-cart', 9001),
       (164, 'main', 22, 'shiny-shop-cart', 9001),
       (165, 'main', 23, 'shiny-shop-cart', 9001),
       (166, 'main', 24, 'shiny-shop-cart', 9001),
       (167, 'main', 25, 'shiny-shop-cart', 9001),
       (168, 'main', 26, 'shiny-shop-cart', 9001),
       (169, 'main', 27, 'shiny-shop-cart', 9001),
       (170, 'main', 28, 'shiny-shop-cart', 9001),
       (171, 'main', 29, 'shiny-shop-cart', 9001),
       (172, 'feature/SHOP-153-save-for-later', 1, 'shiny-shop-cart', 9001),
       (173, 'feature/SHOP-153-save-for-later', 2, 'shiny-shop-cart', 9001),
       (174, 'feature/SHOP-153-save-for-later', 3, 'shiny-shop-cart', 9001),
       (175, 'feature/SHOP-153-save-for-later', 4, 'shiny-shop-cart', 9001),
       (176, 'feature/SHOP-153-save-for-later', 5, 'shiny-shop-cart', 9001),
       (177, 'feature/SHOP-153-save-for-later', 6, 'shiny-shop-cart', 9001),
       (178, 'feature/SHOP-153-save-for-later', 7, 'shiny-shop-cart', 9001),
       (179, 'feature/SHOP-153-save-for-later', 8, 'shiny-shop-cart', 9001),
       (180, 'feature/SHOP-131-cart-persistence', 1, 'shiny-shop-cart', 9001),
       (181, 'feature/SHOP-131-cart-persistence', 2, 'shiny-shop-cart', 9001),
       (182, 'feature/SHOP-131-cart-persistence', 3, 'shiny-shop-cart', 9001),
       (183, 'feature/SHOP-131-cart-persistence', 4, 'shiny-shop-cart', 9001),
       (184, 'feature/SHOP-131-cart-persistence', 5, 'shiny-shop-cart', 9001),
       (185, 'feature/SHOP-131-cart-persistence', 6, 'shiny-shop-cart', 9001),
       (186, 'feature/SHOP-131-cart-persistence', 7, 'shiny-shop-cart', 9001),
       (187, 'feature/SHOP-131-cart-persistence', 8, 'shiny-shop-cart', 9001),
       (188, 'feature/SHOP-131-cart-persistence', 9, 'shiny-shop-cart', 9001),
       (189, 'feature/SHOP-131-cart-persistence', 10, 'shiny-shop-cart', 9001),
       (190, 'main', 1, 'shiny-shop-checkout', 9001),
       (191, 'main', 2, 'shiny-shop-checkout', 9001),
       (192, 'main', 3, 'shiny-shop-checkout', 9001),
       (193, 'main', 4, 'shiny-shop-checkout', 9001),
       (194, 'main', 5, 'shiny-shop-checkout', 9001),
       (195, 'main', 6, 'shiny-shop-checkout', 9001),
       (196, 'main', 7, 'shiny-shop-checkout', 9001),
       (197, 'main', 8, 'shiny-shop-checkout', 9001),
       (198, 'main', 9, 'shiny-shop-checkout', 9001),
       (199, 'main', 10, 'shiny-shop-checkout', 9001),
       (200, 'main', 11, 'shiny-shop-checkout', 9001),
       (201, 'main', 12, 'shiny-shop-checkout', 9001),
       (202, 'main', 13, 'shiny-shop-checkout', 9001),
       (203, 'main', 14, 'shiny-shop-checkout', 9001),
       (204, 'main', 15, 'shiny-shop-checkout', 9001),
       (205, 'main', 16, 'shiny-shop-checkout', 9001),
       (206, 'main', 17, 'shiny-shop-checkout', 9001),
       (207, 'main', 18, 'shiny-shop-checkout', 9001),
       (208, 'main', 19, 'shiny-shop-checkout', 9001),
       (209, 'main', 20, 'shiny-shop-checkout', 9001),
       (210, 'main', 21, 'shiny-shop-checkout', 9001),
       (211, 'main', 22, 'shiny-shop-checkout', 9001),
       (212, 'main', 23, 'shiny-shop-checkout', 9001),
       (213, 'main', 24, 'shiny-shop-checkout', 9001),
       (214, 'main', 25, 'shiny-shop-checkout', 9001),
       (215, 'main', 26, 'shiny-shop-checkout', 9001),
       (216, 'main', 27, 'shiny-shop-checkout', 9001),
       (217, 'main', 28, 'shiny-shop-checkout', 9001),
       (218, 'main', 29, 'shiny-shop-checkout', 9001),
       (219, 'main', 30, 'shiny-shop-checkout', 9001),
       (220, 'main', 31, 'shiny-shop-checkout', 9001),
       (221, 'main', 32, 'shiny-shop-checkout', 9001),
       (222, 'main', 33, 'shiny-shop-checkout', 9001),
       (223, 'main', 34, 'shiny-shop-checkout', 9001),
       (224, 'main', 35, 'shiny-shop-checkout', 9001),
       (225, 'main', 36, 'shiny-shop-checkout', 9001),
       (226, 'main', 37, 'shiny-shop-checkout', 9001),
       (227, 'main', 38, 'shiny-shop-checkout', 9001),
       (228, 'main', 39, 'shiny-shop-checkout', 9001),
       (229, 'main', 40, 'shiny-shop-checkout', 9001),
       (230, 'main', 41, 'shiny-shop-checkout', 9001),
       (231, 'feature/SHOP-161-guest-checkout', 1, 'shiny-shop-checkout', 9001),
       (232, 'feature/SHOP-161-guest-checkout', 2, 'shiny-shop-checkout', 9001),
       (233, 'feature/SHOP-161-guest-checkout', 3, 'shiny-shop-checkout', 9001),
       (234, 'feature/SHOP-161-guest-checkout', 4, 'shiny-shop-checkout', 9001),
       (235, 'feature/SHOP-161-guest-checkout', 5, 'shiny-shop-checkout', 9001),
       (236, 'feature/SHOP-161-guest-checkout', 6, 'shiny-shop-checkout', 9001),
       (237, 'feature/SHOP-161-guest-checkout', 7, 'shiny-shop-checkout', 9001),
       (238, 'feature/SHOP-161-guest-checkout', 8, 'shiny-shop-checkout', 9001),
       (239, 'feature/SHOP-161-guest-checkout', 9, 'shiny-shop-checkout', 9001),
       (240, 'feature/SHOP-161-guest-checkout', 10, 'shiny-shop-checkout', 9001),
       (241, 'feature/SHOP-161-guest-checkout', 11, 'shiny-shop-checkout', 9001),
       (242, 'feature/SHOP-161-guest-checkout', 12, 'shiny-shop-checkout', 9001),
       (243, 'feature/SHOP-161-guest-checkout', 13, 'shiny-shop-checkout', 9001),
       (244, 'feature/SHOP-161-guest-checkout', 14, 'shiny-shop-checkout', 9001),
       (245, 'feature/SHOP-149-address-autocomplete', 1, 'shiny-shop-checkout', 9001),
       (246, 'feature/SHOP-149-address-autocomplete', 2, 'shiny-shop-checkout', 9001),
       (247, 'feature/SHOP-149-address-autocomplete', 3, 'shiny-shop-checkout', 9001),
       (248, 'feature/SHOP-149-address-autocomplete', 4, 'shiny-shop-checkout', 9001),
       (249, 'feature/SHOP-120-one-page-checkout', 1, 'shiny-shop-checkout', 9001),
       (250, 'feature/SHOP-120-one-page-checkout', 2, 'shiny-shop-checkout', 9001),
       (251, 'feature/SHOP-120-one-page-checkout', 3, 'shiny-shop-checkout', 9001),
       (252, 'feature/SHOP-120-one-page-checkout', 4, 'shiny-shop-checkout', 9001),
       (253, 'feature/SHOP-120-one-page-checkout', 5, 'shiny-shop-checkout', 9001),
       (254, 'feature/SHOP-120-one-page-checkout', 6, 'shiny-shop-checkout', 9001),
       (255, 'feature/SHOP-120-one-page-checkout', 7, 'shiny-shop-checkout', 9001),
       (256, 'feature/SHOP-120-one-page-checkout', 8, 'shiny-shop-checkout', 9001),
       (257, 'feature/SHOP-120-one-page-checkout', 9, 'shiny-shop-checkout', 9001),
       (258, 'main', 1, 'shiny-shop-payment', 9001),
       (259, 'main', 2, 'shiny-shop-payment', 9001),
       (260, 'main', 3, 'shiny-shop-payment', 9001),
       (261, 'main', 4, 'shiny-shop-payment', 9001),
       (262, 'main', 5, 'shiny-shop-payment', 9001),
       (263, 'main', 6, 'shiny-shop-payment', 9001),
       (264, 'main', 7, 'shiny-shop-payment', 9001),
       (265, 'main', 8, 'shiny-shop-payment', 9001),
       (266, 'main', 9, 'shiny-shop-payment', 9001),
       (267, 'main', 10, 'shiny-shop-payment', 9001),
       (268, 'main', 11, 'shiny-shop-payment', 9001),
       (269, 'main', 12, 'shiny-shop-payment', 9001),
       (270, 'main', 13, 'shiny-shop-payment', 9001),
       (271, 'main', 14, 'shiny-shop-payment', 9001),
       (272, 'main', 15, 'shiny-shop-payment', 9001),
       (273, 'main', 16, 'shiny-shop-payment', 9001),
       (274, 'main', 17, 'shiny-shop-payment', 9001),
       (275, 'main', 18, 'shiny-shop-payment', 9001),
       (276, 'main', 19, 'shiny-shop-payment', 9001),
       (277, 'main', 20, 'shiny-shop-payment', 9001),
       (278, 'main', 21, 'shiny-shop-payment', 9001),
       (279, 'main', 22, 'shiny-shop-payment', 9001),
       (280, 'main', 23, 'shiny-shop-payment', 9001),
       (281, 'main', 24, 'shiny-shop-payment', 9001),
       (282, 'main', 25, 'shiny-shop-payment', 9001),
       (283, 'main', 26, 'shiny-shop-payment', 9001),
       (284, 'main', 27, 'shiny-shop-payment', 9001),
       (285, 'main', 28, 'shiny-shop-payment', 9001),
       (286, 'main', 29, 'shiny-shop-payment', 9001),
       (287, 'main', 30, 'shiny-shop-payment', 9001),
       (288, 'main', 31, 'shiny-shop-payment', 9001),
       (289, 'main', 32, 'shiny-shop-payment', 9001),
       (290, 'main', 33, 'shiny-shop-payment', 9001),
       (291, 'feature/SHOP-160-apple-pay', 1, 'shiny-shop-payment', 9001),
       (292, 'feature/SHOP-160-apple-pay', 2, 'shiny-shop-payment', 9001),
       (293, 'feature/SHOP-160-apple-pay', 3, 'shiny-shop-payment', 9001),
       (294, 'feature/SHOP-160-apple-pay', 4, 'shiny-shop-payment', 9001),
       (295, 'feature/SHOP-160-apple-pay', 5, 'shiny-shop-payment', 9001),
       (296, 'feature/SHOP-160-apple-pay', 6, 'shiny-shop-payment', 9001),
       (297, 'feature/SHOP-160-apple-pay', 7, 'shiny-shop-payment', 9001),
       (298, 'feature/SHOP-166-paypal-refunds', 1, 'shiny-shop-payment', 9001),
       (299, 'feature/SHOP-166-paypal-refunds', 2, 'shiny-shop-payment', 9001),
       (300, 'feature/SHOP-166-paypal-refunds', 3, 'shiny-shop-payment', 9001),
       (301, 'bugfix/SHOP-171-3ds-timeout', 1, 'shiny-shop-payment', 9001),
       (302, 'bugfix/SHOP-171-3ds-timeout', 2, 'shiny-shop-payment', 9001),
       (303, 'main', 1, 'shiny-shop-customer', 9001),
       (304, 'main', 2, 'shiny-shop-customer', 9001),
       (305, 'main', 3, 'shiny-shop-customer', 9001),
       (306, 'main', 4, 'shiny-shop-customer', 9001),
       (307, 'main', 5, 'shiny-shop-customer', 9001),
       (308, 'main', 6, 'shiny-shop-customer', 9001),
       (309, 'main', 7, 'shiny-shop-customer', 9001),
       (310, 'main', 8, 'shiny-shop-customer', 9001),
       (311, 'main', 9, 'shiny-shop-customer', 9001),
       (312, 'main', 10, 'shiny-shop-customer', 9001),
       (313, 'main', 11, 'shiny-shop-customer', 9001),
       (314, 'main', 12, 'shiny-shop-customer', 9001),
       (315, 'main', 13, 'shiny-shop-customer', 9001),
       (316, 'main', 14, 'shiny-shop-customer', 9001),
       (317, 'main', 15, 'shiny-shop-customer', 9001),
       (318, 'main', 16, 'shiny-shop-customer', 9001),
       (319, 'main', 17, 'shiny-shop-customer', 9001),
       (320, 'main', 18, 'shiny-shop-customer', 9001),
       (321, 'main', 19, 'shiny-shop-customer', 9001),
       (322, 'main', 20, 'shiny-shop-customer', 9001),
       (323, 'main', 21, 'shiny-shop-customer', 9001),
       (324, 'main', 22, 'shiny-shop-customer', 9001),
       (325, 'main', 23, 'shiny-shop-customer', 9001),
       (326, 'main', 24, 'shiny-shop-customer', 9001),
       (327, 'main', 25, 'shiny-shop-customer', 9001),
       (328, 'feature/SHOP-145-wishlist', 1, 'shiny-shop-customer', 9001),
       (329, 'feature/SHOP-145-wishlist', 2, 'shiny-shop-customer', 9001),
       (330, 'feature/SHOP-145-wishlist', 3, 'shiny-shop-customer', 9001),
       (331, 'feature/SHOP-145-wishlist', 4, 'shiny-shop-customer', 9001),
       (332, 'feature/SHOP-145-wishlist', 5, 'shiny-shop-customer', 9001),
       (333, 'feature/SHOP-145-wishlist', 6, 'shiny-shop-customer', 9001),
       (334, 'feature/SHOP-158-gdpr-data-export', 1, 'shiny-shop-customer', 9001),
       (335, 'feature/SHOP-158-gdpr-data-export', 2, 'shiny-shop-customer', 9001),
       (336, 'feature/SHOP-158-gdpr-data-export', 3, 'shiny-shop-customer', 9001),
       (337, 'feature/SHOP-158-gdpr-data-export', 4, 'shiny-shop-customer', 9001),
       (338, 'feature/SHOP-158-gdpr-data-export', 5, 'shiny-shop-customer', 9001),
       (339, 'feature/SHOP-109-social-login', 1, 'shiny-shop-customer', 9001),
       (340, 'feature/SHOP-109-social-login', 2, 'shiny-shop-customer', 9001),
       (341, 'feature/SHOP-109-social-login', 3, 'shiny-shop-customer', 9001),
       (342, 'feature/SHOP-109-social-login', 4, 'shiny-shop-customer', 9001),
       (343, 'feature/SHOP-109-social-login', 5, 'shiny-shop-customer', 9001),
       (344, 'feature/SHOP-109-social-login', 6, 'shiny-shop-customer', 9001),
       (345, 'feature/SHOP-109-social-login', 7, 'shiny-shop-customer', 9001),
       (346, 'feature/SHOP-109-social-login', 8, 'shiny-shop-customer', 9001),
       (347, 'feature/SHOP-109-social-login', 9, 'shiny-shop-customer', 9001),
       (348, 'feature/SHOP-109-social-login', 10, 'shiny-shop-customer', 9001),
       (349, 'feature/SHOP-109-social-login', 11, 'shiny-shop-customer', 9001);

-- the data of the builds (what CI sent: revision, test result, image)
update build set data = '{"revision":"28f004817e6ddce7a7ace732f6fadfa7e5c15b62","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:1"}' where id = 1;
update build set data = '{"revision":"609e467ada679f818a119b9e16bc17328f7b7676","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:2"}' where id = 2;
update build set data = '{"revision":"12e74f7bfab36728a78beb7e0787c0de2f960063","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:3"}' where id = 3;
update build set data = '{"revision":"ac8efe121c5989f1ba2dde83458bfed0a712755f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:4"}' where id = 4;
update build set data = '{"revision":"53a12945a93258ef7777682c5796a670482c590e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:5"}' where id = 5;
update build set data = '{"revision":"789c1af40ce8fcc945ac16b9c20dbc210f8a7abf","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/6/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:6"}' where id = 6;
update build set data = '{"revision":"3226db943c3ae353fb14628e90b401a6c1cc0aff","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:7"}' where id = 7;
update build set data = '{"revision":"bbeeb6361d33bc6d96f0da847a2a3b87b9c8b9ff","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/8/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:8"}' where id = 8;
update build set data = '{"revision":"5ead703a84c4b877678537a368e58909ccb2b416","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:9"}' where id = 9;
update build set data = '{"revision":"64b936976b4b76b0e179f773a6e0f3c09514b7dd","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/10/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:10"}' where id = 10;
update build set data = '{"revision":"84a67245a398d022d4351df48322905089933837","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/11/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:11"}' where id = 11;
update build set data = '{"revision":"ac9130f4547c17d30e3a655f20731ab24c8b1eb4","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/12/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:12"}' where id = 12;
update build set data = '{"revision":"4495f8b438d889d2b47a5c1dca3ab343ac333b68","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/13/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:13"}' where id = 13;
update build set data = '{"revision":"ec925f09a227f03977dde229df88ae4d6c2386e5","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/14/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:14"}' where id = 14;
update build set data = '{"revision":"2fd7b23abb262a934ce15c61aa0336d98b8c82f1","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/15/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:15"}' where id = 15;
update build set data = '{"revision":"8f39aaa5729ad53c7891da33e83a9d40b183256e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/16/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:16"}' where id = 16;
update build set data = '{"revision":"68340c65d27cb2382bedda16e5a9f6b1a29709bf","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/17/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:17"}' where id = 17;
update build set data = '{"revision":"acb70dd842762334d00f7b11205fe2f708c1d781","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/18/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:18"}' where id = 18;
update build set data = '{"revision":"56e78ec73ceb08318744ee926d9336c0f9c4b930","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/19/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:19"}' where id = 19;
update build set data = '{"revision":"ea44bd0d405eb3114b68dba7a2bb831db338afd6","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/20/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:20"}' where id = 20;
update build set data = '{"revision":"8a42827ff0d379d72f8cbeb2670c1cd355555e31","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/21/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:21"}' where id = 21;
update build set data = '{"revision":"0484f9d69de18a44adff32f535dd8954a7f8022a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/22/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:22"}' where id = 22;
update build set data = '{"revision":"1216b6dc7f11ee19d49dca71e615dc020b7ef25e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/23/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:23"}' where id = 23;
update build set data = '{"revision":"76dca866649b38090780b8cf550342650f66fa84","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/24/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:24"}' where id = 24;
update build set data = '{"revision":"3fde05b4a886904732dce8117c77833f338fcaab","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/25/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:25"}' where id = 25;
update build set data = '{"revision":"4e692bf19b26be74c86308a3429b6def559c11d4","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/26/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:26","release.version":"2026.10.0","release.name":"Amber-Anchor","release.date":"2026-10-05"}' where id = 26;
update build set data = '{"revision":"5ab4e22fcf6f4db354971bda513b7c4fd711cad0","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/27/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:27"}' where id = 27;
update build set data = '{"revision":"265aad9d9891befeff2ea35374d7a29152c78612","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/28/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:28"}' where id = 28;
update build set data = '{"revision":"909af79295cb93899543cba6ce3bdd3e61eaad36","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/29/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:29"}' where id = 29;
update build set data = '{"revision":"b05f1dfa80c64aa5a38462746892d473b766ca85","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/30/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:30"}' where id = 30;
update build set data = '{"revision":"5595e972e002031c1e81f5e120ba87065065c310","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/31/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:31"}' where id = 31;
update build set data = '{"revision":"6b29507f90f6fc3a816f116c9967c0f481bd940d","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/32/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:32"}' where id = 32;
update build set data = '{"revision":"0672a2d5b54fcf6efc92ec143ecdfb0717cf7c93","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/33/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:33"}' where id = 33;
update build set data = '{"revision":"c6908d21ad17cc630e902d8c874bf832499b9335","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/34/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:34"}' where id = 34;
update build set data = '{"revision":"c408bb209c6976ca6ebebbaa3717e83bf2429704","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/35/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:35"}' where id = 35;
update build set data = '{"revision":"e47480cd1c4da0c781178585ee15665f93eb7dfc","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/36/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:36","release.version":"2026.10.1","release.name":"Brisk-Badger","release.date":"2026-10-19"}' where id = 36;
update build set data = '{"revision":"ee4a3a476ee7d26bd214f9aee4b48ab163450b68","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/37/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:37"}' where id = 37;
update build set data = '{"revision":"05993c104815f80997335aadfb4e5a1f35bc3463","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/38/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:38"}' where id = 38;
update build set data = '{"revision":"22c23a4d9199253b8ce835186a095690c6bf534f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/39/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:39"}' where id = 39;
update build set data = '{"revision":"a9211f54dd84304829061c654529c73692f97ccb","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/40/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:40"}' where id = 40;
update build set data = '{"revision":"a1a79c5e25605538fc7e473cdca4f658df02c758","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/41/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:41"}' where id = 41;
update build set data = '{"revision":"7d74859ebf520c113930125c960eab6de636a41e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/42/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:42"}' where id = 42;
update build set data = '{"revision":"65612807a769200c52f888ba3de53cbe4d95761d","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/43/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:43"}' where id = 43;
update build set data = '{"revision":"4ea578a6b5ae2d8a6719be919a62b80dde5a90f6","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/44/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:44","release.version":"2026.11.0","release.name":"Cosmic-Cactus","release.date":"2026-11-09"}' where id = 44;
update build set data = '{"revision":"f503663dcfee5c6a63d7e4b03fae0f1443d57ffb","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/45/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:45"}' where id = 45;
update build set data = '{"revision":"3a3eee8ae9826776dce0d0ce2de264cfba9fca54","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/46/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:46"}' where id = 46;
update build set data = '{"revision":"e0888a2eb3617b70ac9e918fc70382f827affc00","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/47/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:47"}' where id = 47;
update build set data = '{"revision":"a1022ea8b99bbe8d19d6c6d86545069b17d50929","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/main/48/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:48"}' where id = 48;
update build set data = '{"revision":"72a43872372e4047865b02cad34d0c19f904465a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-142-bundle-discounts/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-142-1"}' where id = 49;
update build set data = '{"revision":"1c5732062ba210d85cb93df4ddae503bbd858790","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-142-bundle-discounts/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-142-2"}' where id = 50;
update build set data = '{"revision":"7c8bce257f096629071ed370d59248af00e41968","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-142-bundle-discounts/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-142-3"}' where id = 51;
update build set data = '{"revision":"4d5ae17a8cebb116d7fb371954558a0d72aa291c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-142-bundle-discounts/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-142-4"}' where id = 52;
update build set data = '{"revision":"2b35d8f472e6d4aa3bb1ffd0999424010c11f880","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-142-bundle-discounts/5/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-142-5"}' where id = 53;
update build set data = '{"revision":"6f923752a9ba323d62f7ff22ba95822fb1c36695","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-142-bundle-discounts/6/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-142-6"}' where id = 54;
update build set data = '{"revision":"64a9d9e23aa3b80a42cdbf88c748b5fb6be400ca","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-142-bundle-discounts/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-142-7"}' where id = 55;
update build set data = '{"revision":"c8e6c223c176c6e21d0ff7fd60bc39610e184a6e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-142-bundle-discounts/8/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-142-8"}' where id = 56;
update build set data = '{"revision":"1e6a21488e2841cfae08e7565a9d8212cd7095d8","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-142-bundle-discounts/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-142-9"}' where id = 57;
update build set data = '{"revision":"8d90ec86b2e71036672542f7a5d9489be6c639fa","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-161-guest-checkout/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-161-1"}' where id = 58;
update build set data = '{"revision":"88df10aae95ef86c5620ca7c8b90744192c4d439","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-161-guest-checkout/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-161-2"}' where id = 59;
update build set data = '{"revision":"abd0ed3f7e1029ee5a38629fda7f3ae8e66b4898","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-161-guest-checkout/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-161-3"}' where id = 60;
update build set data = '{"revision":"dfa37c1848875902a3ff08c77e550720bcda22d9","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-161-guest-checkout/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-161-4"}' where id = 61;
update build set data = '{"revision":"19634e5e0d33f58b08004c842ed73f09ca2b9be8","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-161-guest-checkout/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-161-5"}' where id = 62;
update build set data = '{"revision":"0fdb6832a6708189493e656be7bb5fa0d809403a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-161-guest-checkout/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-161-6"}' where id = 63;
update build set data = '{"revision":"1af63c7261a9dde796d8132e630db4c31075f4b4","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-161-guest-checkout/7/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-161-7"}' where id = 64;
update build set data = '{"revision":"6cff2e9ace82d11ab53c47a407aa4b1444d7144e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-161-guest-checkout/8/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-161-8"}' where id = 65;
update build set data = '{"revision":"ea02c6c592451c3f46ce981ccd284da6367b748e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-161-guest-checkout/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-161-9"}' where id = 66;
update build set data = '{"revision":"78d939869df9cd2b510f5f4d49ad5fdba88fcb8a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-161-guest-checkout/10/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-161-10"}' where id = 67;
update build set data = '{"revision":"51740940d4ef2ab6af30f08bc7ec7dee21c871c4","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-161-guest-checkout/11/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-161-11"}' where id = 68;
update build set data = '{"revision":"9b16512e925308363e3c1bce626513a2d6598c73","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-161-guest-checkout/12/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-161-12"}' where id = 69;
update build set data = '{"revision":"1f0c23d4abc8a52498648841d5687ecc12ee2a7e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-163-dark-mode/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-163-1"}' where id = 70;
update build set data = '{"revision":"caacacbdd695af0b8b255427c173093d33b9a72b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-163-dark-mode/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-163-2"}' where id = 71;
update build set data = '{"revision":"4d2ce3ed159ee2d1c2ac9fb828edb566a1f09f54","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-163-dark-mode/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-163-3"}' where id = 72;
update build set data = '{"revision":"4c48fbd4de2479da828ab1ad23233c9ee9cc8c81","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-163-dark-mode/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-163-4"}' where id = 73;
update build set data = '{"revision":"0bc519c504ef87a8ecbefbf62b51473fcc63e970","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-163-dark-mode/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-163-5"}' where id = 74;
update build set data = '{"revision":"f36007ddc1dbf6b76004cb137d30c6ee9b9d5902","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-128-product-image-zoom/1/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-128-1"}' where id = 75;
update build set data = '{"revision":"daba7d94341609370b8cb015007887cb9070d1a8","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-128-product-image-zoom/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-128-2"}' where id = 76;
update build set data = '{"revision":"c9c5879e6392e22d073a65a36eab333f747921d0","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-128-product-image-zoom/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-128-3"}' where id = 77;
update build set data = '{"revision":"f26f0d6d65744d760a0300c47b3bfda821887ac4","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-128-product-image-zoom/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-128-4"}' where id = 78;
update build set data = '{"revision":"424cac358454bf1bc2da90f25209cfd3e5180838","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-128-product-image-zoom/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-128-5"}' where id = 79;
update build set data = '{"revision":"92c7b234fc15b635188ca7be8694c4cc5da956dd","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-128-product-image-zoom/6/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-128-6"}' where id = 80;
update build set data = '{"revision":"0562f06a8b295a1f5e7959e05a8db3a619080319","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-storefront/job/feature%2FSHOP-128-product-image-zoom/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-storefront:shop-128-7"}' where id = 81;
update build set data = '{"revision":"e0ac035295a27162afc9571f3e7e8eed8da11228","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:1"}' where id = 82;
update build set data = '{"revision":"4cc932bc9e184dcbed595782d503c2e76327783f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:2"}' where id = 83;
update build set data = '{"revision":"e0547653322652f003d4eafaf056ee29f303c8c3","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:3"}' where id = 84;
update build set data = '{"revision":"71d98f50e51536370786ab9a3cd2826db845382c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/4/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:4"}' where id = 85;
update build set data = '{"revision":"5e21d9fbecaca6a9f02bf750ffb47025acfcc64c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:5"}' where id = 86;
update build set data = '{"revision":"f9f7be6629bd65368ad7be5c3305563d50ca7f0a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:6"}' where id = 87;
update build set data = '{"revision":"e243c38317bb6896d57cc6a13e49706c94af8ba2","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:7"}' where id = 88;
update build set data = '{"revision":"30acae1d38a2ef4a498d691d938661e91050120f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/8/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:8"}' where id = 89;
update build set data = '{"revision":"f18e579009526be88368b97a550cfd4fdc497100","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:9"}' where id = 90;
update build set data = '{"revision":"605854ddc05150103b7513734763b4517d8d1255","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/10/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:10"}' where id = 91;
update build set data = '{"revision":"517118033891b2e4c70148b39ba045992fe75d27","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/11/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:11"}' where id = 92;
update build set data = '{"revision":"e729f2eefbbdedb38f2e86f9f166598ac2300883","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/12/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:12"}' where id = 93;
update build set data = '{"revision":"01b3360f16429d6323bcc814e2ccf0220dbe0c5d","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/13/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:13"}' where id = 94;
update build set data = '{"revision":"069971416f2b4ecb2fb408df473fa2c9a8212be0","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/14/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:14"}' where id = 95;
update build set data = '{"revision":"b0245b8e9ec79476d655a621b8388898589194ef","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/15/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:15"}' where id = 96;
update build set data = '{"revision":"93de332fa7f49956350affb8e68e313ad984d361","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/16/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:16"}' where id = 97;
update build set data = '{"revision":"8b42abb4ca7256af6802969e38c9e5f02f423168","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/17/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:17"}' where id = 98;
update build set data = '{"revision":"3f404cb518f0492465fa5ac590fc18ff0a0346c0","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/18/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:18"}' where id = 99;
update build set data = '{"revision":"bd2613ea3507399512799362e8c274b2b1ceb22a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/19/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:19"}' where id = 100;
update build set data = '{"revision":"0913f097765694169f52b3fde0219956c6c6cfe7","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/20/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:20","release.version":"2026.10.0","release.name":"Amber-Anchor","release.date":"2026-10-05"}' where id = 101;
update build set data = '{"revision":"67a337bf22931c93547bffb16fc9c4ffc18ed6ba","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/21/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:21"}' where id = 102;
update build set data = '{"revision":"d624c2f760247394ec98e74d44ef50e26b097c2a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/22/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:22"}' where id = 103;
update build set data = '{"revision":"98c5144b32afad2ee8f53748851b40e3020eca1c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/23/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:23"}' where id = 104;
update build set data = '{"revision":"88cdaa10f44f8bac02cae0c80633c9a18bb9c206","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/24/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:24"}' where id = 105;
update build set data = '{"revision":"d34b6a0dde8b7210ea470e3cd4f7f64177cf2138","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/25/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:25"}' where id = 106;
update build set data = '{"revision":"bace792b6899e11eaeefa9a07293f3844726792c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/26/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:26"}' where id = 107;
update build set data = '{"revision":"90e433d3bdd53984cb1f4bf1faa8585436b20549","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/27/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:27","release.version":"2026.10.1","release.name":"Brisk-Badger","release.date":"2026-10-19"}' where id = 108;
update build set data = '{"revision":"b99c203c9520dcccfe91a12e3ff8b9d6660a5734","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/28/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:28"}' where id = 109;
update build set data = '{"revision":"47446e49d9866bbfb486419ffbcdb8620d7c4a02","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/29/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:29"}' where id = 110;
update build set data = '{"revision":"2c8b648197c78f115716564b1d605c1e7a339ad9","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/30/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:30"}' where id = 111;
update build set data = '{"revision":"35bc50230734edd4363346bbefa8e870a0fc39d0","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/31/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:31"}' where id = 112;
update build set data = '{"revision":"f87040f8bc03064587e629e74a68a9088a4c68b1","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/32/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:32"}' where id = 113;
update build set data = '{"revision":"c1dc51ad2796a95faafdd838a68f70b1c6153393","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/33/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:33","release.version":"2026.11.0","release.name":"Cosmic-Cactus","release.date":"2026-11-09"}' where id = 114;
update build set data = '{"revision":"def2b1a707a4f54842ce12d7dd652f481d0632a1","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/34/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:34"}' where id = 115;
update build set data = '{"revision":"6cdb4682172656fe42394b5b165b626564e15775","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/35/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:35"}' where id = 116;
update build set data = '{"revision":"b00fd39fa853c4c41421ea4e7a2a2e8832605606","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/main/36/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:36"}' where id = 117;
update build set data = '{"revision":"69e38423194af9d5b202e68c163eb5eb4e125e4d","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-142-bundle-discounts/1/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-142-1"}' where id = 118;
update build set data = '{"revision":"b31462c6b491831f8354d5a049705bd1d9b80bfa","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-142-bundle-discounts/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-142-2"}' where id = 119;
update build set data = '{"revision":"48e4b60c72b63fe34728fd8b1400ae2177ed1624","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-142-bundle-discounts/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-142-3"}' where id = 120;
update build set data = '{"revision":"5bba2eb5a45fa7860e893deba946a98121fd31dd","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-142-bundle-discounts/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-142-4"}' where id = 121;
update build set data = '{"revision":"678dd00bcc4ba95eea78f64871f49c511dd141f2","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-142-bundle-discounts/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-142-5"}' where id = 122;
update build set data = '{"revision":"01b72fafd0f78318b3340c332bfe413ac7283b19","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-142-bundle-discounts/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-142-6"}' where id = 123;
update build set data = '{"revision":"4251eb3d5bf79ccba90a12bd6d4e0cc34879bb56","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-142-bundle-discounts/7/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-142-7"}' where id = 124;
update build set data = '{"revision":"5dd58f07a903b4a5e28d7b1f4f8615edbd5fce0b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-142-bundle-discounts/8/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-142-8"}' where id = 125;
update build set data = '{"revision":"87d36986fa9474b75467314b899392aaca30e97d","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-142-bundle-discounts/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-142-9"}' where id = 126;
update build set data = '{"revision":"9e2b82feeb871a46194199197acb0e4a08f9bc92","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-142-bundle-discounts/10/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-142-10"}' where id = 127;
update build set data = '{"revision":"d46b42fb47dfb39b0a37e6c49553de129ef90b60","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-142-bundle-discounts/11/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-142-11"}' where id = 128;
update build set data = '{"revision":"df1be0d1abc9716f6d23e6491748214e0ec03004","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-157-flash-sale-countdown/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-157-1"}' where id = 129;
update build set data = '{"revision":"5970df0cb4e821b224003ecd913fb77d0b449c0c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-157-flash-sale-countdown/2/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-157-2"}' where id = 130;
update build set data = '{"revision":"e00c59620b94d34e2ce3b3370d7d751af6086ba6","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-157-flash-sale-countdown/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-157-3"}' where id = 131;
update build set data = '{"revision":"2f27a8247192a61f37774be679c826a0ed9696bc","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-157-flash-sale-countdown/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-157-4"}' where id = 132;
update build set data = '{"revision":"fe384a9745b9f708c93b942cd5c3c1c09834c457","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-157-flash-sale-countdown/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-157-5"}' where id = 133;
update build set data = '{"revision":"2bcf05005ec782e0240fff6797cef08485aa25be","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-157-flash-sale-countdown/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-157-6"}' where id = 134;
update build set data = '{"revision":"3ccecae15480cd8abf059b8ebcc4eeaffd30ffa2","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-118-percentage-coupons/1/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-118-1"}' where id = 135;
update build set data = '{"revision":"387e37bc2a9603ee1dae2a51f3aeb77327235c83","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-118-percentage-coupons/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-118-2"}' where id = 136;
update build set data = '{"revision":"f7951bf50cbc3372023273580c3ac35ca2877cfc","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-118-percentage-coupons/3/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-118-3"}' where id = 137;
update build set data = '{"revision":"bbc1eb210ffb78f3e6990f57b108111dad01bbae","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-118-percentage-coupons/4/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-118-4"}' where id = 138;
update build set data = '{"revision":"416c0132afee974fc48e3a482ac821ee27104a6a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-118-percentage-coupons/5/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-118-5"}' where id = 139;
update build set data = '{"revision":"4e93295011db3defbfa3e8aff1ae4b6e3835f434","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-118-percentage-coupons/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-118-6"}' where id = 140;
update build set data = '{"revision":"ac73386bcd4168b9b2a12c7a8102bc562fd3be0c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-118-percentage-coupons/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-118-7"}' where id = 141;
update build set data = '{"revision":"86e4b73d887efec26746b138b6ca003c149f97be","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-offerservice/job/feature%2FSHOP-118-percentage-coupons/8/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-offerservice:shop-118-8"}' where id = 142;
update build set data = '{"revision":"77567d48e13084f0a925e72ccd402475441ed2ad","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:1"}' where id = 143;
update build set data = '{"revision":"286bdcad9bea118d44cad65531d9e10d35b0965f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:2"}' where id = 144;
update build set data = '{"revision":"5c780548ceb5da594c2b1cfc9c16f5509e92261c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:3"}' where id = 145;
update build set data = '{"revision":"6d4e65a82997dd5837c03e43f3734e1792d92810","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:4"}' where id = 146;
update build set data = '{"revision":"70e71b594f9eb98013deb6a79523c53cae677aa6","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:5"}' where id = 147;
update build set data = '{"revision":"a2060635d6aa363a0913b6d1372cda384990cc3b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:6"}' where id = 148;
update build set data = '{"revision":"e805ec6f0c285a213a08d3bb37644f75cda94396","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:7"}' where id = 149;
update build set data = '{"revision":"14496c8e989ba6be4366ace32eaf849c4281b00b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/8/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:8"}' where id = 150;
update build set data = '{"revision":"401afc0819f0d14b29ce25584e352225d383f3c3","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:9"}' where id = 151;
update build set data = '{"revision":"1ad9bc3c817d8f83db54cbabee349691020cf99c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/10/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:10"}' where id = 152;
update build set data = '{"revision":"67d69682763087a8b2ee25622938704fe659b8fe","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/11/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-cart:11"}' where id = 153;
update build set data = '{"revision":"16b5835a89cbec601954b6773044df67410dd665","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/12/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:12"}' where id = 154;
update build set data = '{"revision":"4d5417f279ee7436be390c28d11e1407532625a9","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/13/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:13"}' where id = 155;
update build set data = '{"revision":"fb16d68d393db2244678c50db8e48533fd60a80e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/14/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:14"}' where id = 156;
update build set data = '{"revision":"ecb483a67283337ade2aedd7417b5af0114d7be8","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/15/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:15"}' where id = 157;
update build set data = '{"revision":"64e8cac1f67c8df6291fd7599899a42d51f209bc","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/16/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:16","release.version":"2026.10.0","release.name":"Amber-Anchor","release.date":"2026-10-05"}' where id = 158;
update build set data = '{"revision":"0287f2db4add4b398efabe6669011f8088076c51","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/17/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:17"}' where id = 159;
update build set data = '{"revision":"c8fd56bba4e8e13389a1398076d8672b0a6bf605","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/18/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:18"}' where id = 160;
update build set data = '{"revision":"4000b0065555edf36a8111c936bf138f832491f5","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/19/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:19"}' where id = 161;
update build set data = '{"revision":"decf342b7a1893b2ed7358bd2b6955806aa9aa44","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/20/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:20"}' where id = 162;
update build set data = '{"revision":"3a90b87b4f24572d0a8a9910bb37e214f7fb019a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/21/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:21"}' where id = 163;
update build set data = '{"revision":"c1fca126297c81ef2f1e5d79081c206cb56e7fc1","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/22/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:22","release.version":"2026.10.1","release.name":"Brisk-Badger","release.date":"2026-10-19"}' where id = 164;
update build set data = '{"revision":"70df54d3c7fbdd3df411a9ee318e24dc1912b273","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/23/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:23"}' where id = 165;
update build set data = '{"revision":"6dfa9877086ebea235b80e99c5ae81c67ae8110d","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/24/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:24"}' where id = 166;
update build set data = '{"revision":"24062de44fc2d1cb7252967eb3c9c4574ffdd996","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/25/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:25"}' where id = 167;
update build set data = '{"revision":"e2441193766a06564fc7468954063b2ceb0fba2e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/26/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:26"}' where id = 168;
update build set data = '{"revision":"bc47f008423419010ab4f50d90dfd1b5b0dff88f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/27/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:27","release.version":"2026.11.0","release.name":"Cosmic-Cactus","release.date":"2026-11-09"}' where id = 169;
update build set data = '{"revision":"e3d2e4fb5135f8c0ace16c80533e959ca8daaf02","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/28/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:28"}' where id = 170;
update build set data = '{"revision":"7b8854423a1967ad090178d7a8176cbcdb113bb5","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/main/29/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:29"}' where id = 171;
update build set data = '{"revision":"78bb986c213af611e0391aeaa48f95b80f8d4a38","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-153-save-for-later/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-153-1"}' where id = 172;
update build set data = '{"revision":"bd7385e9ed4e9dd7d51d31bd170e50d2536d21a7","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-153-save-for-later/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-153-2"}' where id = 173;
update build set data = '{"revision":"86d0596070cc80da25bb46355ecb92aca24c9dba","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-153-save-for-later/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-153-3"}' where id = 174;
update build set data = '{"revision":"fb3ef213c612dc6f90fb9ae836535c5788636bac","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-153-save-for-later/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-153-4"}' where id = 175;
update build set data = '{"revision":"9bde2f4190607cc7c0babd7bff1dafb2f1ad256a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-153-save-for-later/5/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-153-5"}' where id = 176;
update build set data = '{"revision":"7e4681c4994e181ef7d725b3a1049c138721f532","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-153-save-for-later/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-153-6"}' where id = 177;
update build set data = '{"revision":"204026403c782b8961205ced2532cc6dc10c0dd8","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-153-save-for-later/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-153-7"}' where id = 178;
update build set data = '{"revision":"b18570656cfec697e60c734be21fe4ef79a11253","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-153-save-for-later/8/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-153-8"}' where id = 179;
update build set data = '{"revision":"d97ad7081f36bdd9e3473bd29cb0a2cfd2f92d8c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-131-cart-persistence/1/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-131-1"}' where id = 180;
update build set data = '{"revision":"fb1c1acd42fb8e22329cb6d36d293c5dad109b1f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-131-cart-persistence/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-131-2"}' where id = 181;
update build set data = '{"revision":"d69fc34b456a0d5f6ce85da1bc1e79ad874eca7a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-131-cart-persistence/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-131-3"}' where id = 182;
update build set data = '{"revision":"b0ab6b3a9764b243b22296b7c6440011cecfc47f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-131-cart-persistence/4/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-131-4"}' where id = 183;
update build set data = '{"revision":"ef09376d3f86e977cd2b44610be494a491a5e5da","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-131-cart-persistence/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-131-5"}' where id = 184;
update build set data = '{"revision":"5a531696f06ce019cef506c1f72b0c802bd961d9","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-131-cart-persistence/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-131-6"}' where id = 185;
update build set data = '{"revision":"931f885d64205af2da49c4cda14dc49db624907e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-131-cart-persistence/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-131-7"}' where id = 186;
update build set data = '{"revision":"6b1c2735fad3110dbaf7f0cc7637b83ab13d4ead","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-131-cart-persistence/8/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-131-8"}' where id = 187;
update build set data = '{"revision":"c945c1a9130ef0191d1f0d240991824d90c592b6","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-131-cart-persistence/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-131-9"}' where id = 188;
update build set data = '{"revision":"b99da71160ec1da3c4a568e515f4084006d047d9","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-cart/job/feature%2FSHOP-131-cart-persistence/10/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-cart:shop-131-10"}' where id = 189;
update build set data = '{"revision":"18c469930a1b1b47c5db740796b7f6f3cf28e1ea","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:1"}' where id = 190;
update build set data = '{"revision":"590fb16825043583f77f3ee492cbb4fa00bbb4f9","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:2"}' where id = 191;
update build set data = '{"revision":"efbf674d2bd95bae5adc854a53bcf60988b48e6a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:3"}' where id = 192;
update build set data = '{"revision":"d2067a5521fa28c04215edb29fc4d2c7b2b2fdee","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:4"}' where id = 193;
update build set data = '{"revision":"c1e256ba22d4bb8dc9fb956b1584d0b37a4ba3a9","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:5"}' where id = 194;
update build set data = '{"revision":"8c6d556dc4c51645fb091db5451f8cb820ca850f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:6"}' where id = 195;
update build set data = '{"revision":"a3d74552038b36ad15ac0aa9576c8d88212f46ef","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:7"}' where id = 196;
update build set data = '{"revision":"958c7ea97243ead667129fe2fc93a73fbb9177c6","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/8/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:8"}' where id = 197;
update build set data = '{"revision":"1036874d9b7334a9c5fb69ca81b4616e043d4330","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:9"}' where id = 198;
update build set data = '{"revision":"57d273d48ed1b2b2a1e308b9527d34f63cd4089b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/10/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:10"}' where id = 199;
update build set data = '{"revision":"912e203e5ce9afee825970f322cb089ced3d3d89","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/11/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:11"}' where id = 200;
update build set data = '{"revision":"098d5d0eac63adec5784aed20e7397e7a2cc85cf","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/12/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:12"}' where id = 201;
update build set data = '{"revision":"80b27244d7405506e32732b6029dbc7e793becc6","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/13/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:13"}' where id = 202;
update build set data = '{"revision":"b8952cf12a91ae411b8d518e7d761bed839d7863","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/14/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:14"}' where id = 203;
update build set data = '{"revision":"5802cd5641472b9a8693c5d7ec7d3b4fbe24d290","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/15/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:15"}' where id = 204;
update build set data = '{"revision":"2e5b481455a4b107deadd44929801707f857fb78","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/16/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:16"}' where id = 205;
update build set data = '{"revision":"a94b35825f74b4d5b1c106f6c2fd10290ebb749d","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/17/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:17"}' where id = 206;
update build set data = '{"revision":"a4c356573d1d78f0876bcb173122c844b7fcf6c6","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/18/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:18"}' where id = 207;
update build set data = '{"revision":"b6d5ba01679bfb3ad1658284d40ac9d2acdd9c21","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/19/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:19"}' where id = 208;
update build set data = '{"revision":"d84bfd1a5eb38371e3107cae7fe1a0b18d47fac8","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/20/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:20"}' where id = 209;
update build set data = '{"revision":"0a31ef4093a5da7a97e0c2611f26ea50fe5580d8","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/21/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:21"}' where id = 210;
update build set data = '{"revision":"78d35ea8032fd0d6c5d11085239251337ec9b321","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/22/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:22"}' where id = 211;
update build set data = '{"revision":"a89948a4473bba2e81c08f30d7b6eb21f1e8a49e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/23/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:23","release.version":"2026.10.0","release.name":"Amber-Anchor","release.date":"2026-10-05"}' where id = 212;
update build set data = '{"revision":"f413af8750046cc1eeeacaef8eac37a5cf6c5629","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/24/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:24"}' where id = 213;
update build set data = '{"revision":"cc92b537b0dbc4e423da2249c48e6d257f914b09","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/25/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:25"}' where id = 214;
update build set data = '{"revision":"887bab279f4424dd942742b2a055a12ce60e2b9e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/26/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:26"}' where id = 215;
update build set data = '{"revision":"265410723b8f56c334ee90bdd78042f80053641b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/27/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:27"}' where id = 216;
update build set data = '{"revision":"113903fd26007fd0e13b9db7e51a0fd89e9d5dae","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/28/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:28"}' where id = 217;
update build set data = '{"revision":"46baa66291f77104fc75a0b0364ff2d5730e681b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/29/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:29"}' where id = 218;
update build set data = '{"revision":"31b99971d3e4a516fd7af5803ab216161bb2f058","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/30/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:30"}' where id = 219;
update build set data = '{"revision":"b2083112715f8ac53544f8fc672418d4c2012f60","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/31/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:31","release.version":"2026.10.1","release.name":"Brisk-Badger","release.date":"2026-10-19"}' where id = 220;
update build set data = '{"revision":"b4eea8b0bcef08ab03cc5b9992237367369f29ba","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/32/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:32"}' where id = 221;
update build set data = '{"revision":"683842d5fd8507f23377875fd3381e5fe3f3d427","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/33/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:33"}' where id = 222;
update build set data = '{"revision":"69ca5103d66c3fa4ffdeff0261f253347c33928d","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/34/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:34"}' where id = 223;
update build set data = '{"revision":"7017e88aa6b6c13f0891e057a0b7ac3812492f07","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/35/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:35"}' where id = 224;
update build set data = '{"revision":"6d11ba638a2387af1f88f508033561a2fd716cd2","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/36/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:36"}' where id = 225;
update build set data = '{"revision":"214a4a88409f553baacbecb2c6a9a6d5215f0ca4","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/37/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:37"}' where id = 226;
update build set data = '{"revision":"9c7cd901712b98f861e2447fe2665be7b0ac6e57","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/38/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:38","release.version":"2026.11.0","release.name":"Cosmic-Cactus","release.date":"2026-11-09"}' where id = 227;
update build set data = '{"revision":"4dc2fbd780d8c881c7bc7cbd9c8b6744421bfbee","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/39/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:39"}' where id = 228;
update build set data = '{"revision":"486d2a7a5dda96d8293662398ff4a4bca4eb95c1","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/40/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:40"}' where id = 229;
update build set data = '{"revision":"ed508e2c5eafa020a1d01ecaae8c9b8f61f1e54a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/main/41/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:41"}' where id = 230;
update build set data = '{"revision":"921e6eaca774555dd14537a7419f9309ccf57d71","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-1"}' where id = 231;
update build set data = '{"revision":"3d4aef3bc7b24474a10b0a5a5243f4582f8ab1de","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-2"}' where id = 232;
update build set data = '{"revision":"740cbaaadbe4fdfe442d6d84fc0d9f18e8881f0e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/3/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-3"}' where id = 233;
update build set data = '{"revision":"0c7b76253e6674ebb923820f0aede90189efc483","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/4/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-4"}' where id = 234;
update build set data = '{"revision":"1e2f20869b6c2dc823e415410fa73615f23a147c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-5"}' where id = 235;
update build set data = '{"revision":"51111aed591887aca96ad913874758f90d6bc4d1","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/6/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-6"}' where id = 236;
update build set data = '{"revision":"60343f30192973a603529e3f661a7ba260a59990","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-7"}' where id = 237;
update build set data = '{"revision":"aa8ef8823eed3cdd792f3d0f13df4e9d33351f78","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/8/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-8"}' where id = 238;
update build set data = '{"revision":"79b6dee690bace1238a61663595ddd011743c295","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-9"}' where id = 239;
update build set data = '{"revision":"d4636b06c64080ddac47555b96624028817d0120","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/10/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-10"}' where id = 240;
update build set data = '{"revision":"004897d75271baa26a988af94ff5c63bccbcbdd4","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/11/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-11"}' where id = 241;
update build set data = '{"revision":"eead39003ef921a8ef654b3280491cf9acd8adc3","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/12/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-12"}' where id = 242;
update build set data = '{"revision":"b58daa0f7bda51eca0d5189587c9a1a13bce09ac","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/13/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-13"}' where id = 243;
update build set data = '{"revision":"08ea022c300345cbcdfb8d9d3996da1674c81d1e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-161-guest-checkout/14/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-161-14"}' where id = 244;
update build set data = '{"revision":"5802b363148886258485875b86aaa68c14d3acd4","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-149-address-autocomplete/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-149-1"}' where id = 245;
update build set data = '{"revision":"5709c008b0269b8991cfd9575fcbe64741cb71ec","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-149-address-autocomplete/2/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-149-2"}' where id = 246;
update build set data = '{"revision":"11e26d354f0061a9cd0cb0920c12de95314e21e9","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-149-address-autocomplete/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-149-3"}' where id = 247;
update build set data = '{"revision":"8437b3a8aac956b3e8f3c530e97b5f296c71f444","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-149-address-autocomplete/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-149-4"}' where id = 248;
update build set data = '{"revision":"da4d934f7454f611d45195dd26dd2a00822313a9","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-120-one-page-checkout/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-120-1"}' where id = 249;
update build set data = '{"revision":"de26994c7f706b9e4f7b73711ce144577e860d8c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-120-one-page-checkout/2/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-120-2"}' where id = 250;
update build set data = '{"revision":"3169f12c3f0e27a4eb5153e077a1e0a29e28a4f8","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-120-one-page-checkout/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-120-3"}' where id = 251;
update build set data = '{"revision":"eb21757a9425f4d254b85cc87c22466a59c7045c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-120-one-page-checkout/4/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-120-4"}' where id = 252;
update build set data = '{"revision":"88e94939faa0e624f4b86a79ec6e07103a5b1ecb","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-120-one-page-checkout/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-120-5"}' where id = 253;
update build set data = '{"revision":"4d6b71f013d40e8f5425f181c62a5177880d051a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-120-one-page-checkout/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-120-6"}' where id = 254;
update build set data = '{"revision":"a4bf43a3358ad2ff88bdf93146a9c63ab6233f48","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-120-one-page-checkout/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-120-7"}' where id = 255;
update build set data = '{"revision":"6115976234446b5927a075bb552cbbe079895d2e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-120-one-page-checkout/8/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-120-8"}' where id = 256;
update build set data = '{"revision":"ca5d07f9d060ce39548cb68e6f5bbcdf9d190aff","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-checkout/job/feature%2FSHOP-120-one-page-checkout/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-checkout:shop-120-9"}' where id = 257;
update build set data = '{"revision":"03b3c91671767d68be26e470b4f0729525f26e07","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:1"}' where id = 258;
update build set data = '{"revision":"6bf3e30c6fba7bdd1aa2650fd06475c0791d864e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:2"}' where id = 259;
update build set data = '{"revision":"6065552fa7551ee8815c4c715e110c4b9ce223de","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/3/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-payment:3"}' where id = 260;
update build set data = '{"revision":"fd416bb02699ffb260def8e0e8f448365de5daba","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:4"}' where id = 261;
update build set data = '{"revision":"b9b2465a9ccfa847470a138a1bfcf8fb6f493144","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:5"}' where id = 262;
update build set data = '{"revision":"ad4f741e7b91069c65cd37f1ae5d9cf8c646b63d","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:6"}' where id = 263;
update build set data = '{"revision":"665baa3010c64571cc695c6770b66e1e591740fd","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:7"}' where id = 264;
update build set data = '{"revision":"a98236693cc713b2c23bbb09e76ebc01258e05ca","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/8/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:8"}' where id = 265;
update build set data = '{"revision":"93ee6062aa4437469ac31fbbd6bc1dcec247948c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:9"}' where id = 266;
update build set data = '{"revision":"cc8905f61ef4ed8dc10617ac8727bbf42d0cf13c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/10/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:10"}' where id = 267;
update build set data = '{"revision":"77091ea1f60929942f95138c2172eb9fe6a9b47a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/11/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:11"}' where id = 268;
update build set data = '{"revision":"94cdb7755d0e1bb94632e381567583488d2bedfa","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/12/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:12"}' where id = 269;
update build set data = '{"revision":"241951e9ae480720956fdd499c8604db8957bccc","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/13/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:13"}' where id = 270;
update build set data = '{"revision":"8a0cfeea1af23bf28340fddd479eef98d0bbdb9b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/14/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:14"}' where id = 271;
update build set data = '{"revision":"baabac92ae932596e0f0a9dc04540e956e5851fb","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/15/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:15"}' where id = 272;
update build set data = '{"revision":"52859bb9622d15f2ef569bc55c371858f9e5cc7e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/16/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-payment:16"}' where id = 273;
update build set data = '{"revision":"473f78ec549cfd53b2eb8bc3f3af49c0c370ae07","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/17/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:17"}' where id = 274;
update build set data = '{"revision":"1390767ade25b8e2e6dba27f1672f9e7bd67fb80","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/18/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:18","release.version":"2026.10.0","release.name":"Amber-Anchor","release.date":"2026-10-05"}' where id = 275;
update build set data = '{"revision":"3c6eb911a50ff2f31a2263fbfa19bf6352e4cf6d","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/19/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:19"}' where id = 276;
update build set data = '{"revision":"d40437db610f2a0766cc2e302c98e4fbf15e338b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/20/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:20"}' where id = 277;
update build set data = '{"revision":"53f5a93a95812232add26002fff352a4d46b8a0f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/21/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-payment:21"}' where id = 278;
update build set data = '{"revision":"448546a8b376088ecdca7f8afe11be6ce2a58c73","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/22/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:22"}' where id = 279;
update build set data = '{"revision":"139b0f8dac89ea9bf8e046bf36f40601c77a9738","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/23/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:23"}' where id = 280;
update build set data = '{"revision":"d7e0909e824c3a57e62157921f7e06a2c41ec441","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/24/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:24"}' where id = 281;
update build set data = '{"revision":"7b4d4fd6658e3691969b486f1a67bb29bdecb286","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/25/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:25","release.version":"2026.10.1","release.name":"Brisk-Badger","release.date":"2026-10-19"}' where id = 282;
update build set data = '{"revision":"03b0fe47cbf1715bbd675bdaf5c044bfa562e089","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/26/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:26"}' where id = 283;
update build set data = '{"revision":"c1de1ae7b43724d396bcf7e632212f6d2d2408a8","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/27/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:27"}' where id = 284;
update build set data = '{"revision":"c37ef3c780d84fc5570b20f65a48c2133b1dcf27","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/28/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:28"}' where id = 285;
update build set data = '{"revision":"e18605f90d421ba3e2574ce545584a679aec7ce0","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/29/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:29"}' where id = 286;
update build set data = '{"revision":"e712fff42107aefbd208fffa73ef611727a732d5","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/30/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:30","release.version":"2026.11.0","release.name":"Cosmic-Cactus","release.date":"2026-11-09"}' where id = 287;
update build set data = '{"revision":"4eca5340f61f22815c46904865f460e8d8ac36f0","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/31/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:31"}' where id = 288;
update build set data = '{"revision":"16ce4889caed232136b2bb70cd3592a6b26dc416","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/32/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:32"}' where id = 289;
update build set data = '{"revision":"8b3dab90fb5ea7d62e312b0f46abdb0b6c1425d5","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/main/33/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:33"}' where id = 290;
update build set data = '{"revision":"0dad738644d88cd49ce823215c8327204c39d6f9","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/feature%2FSHOP-160-apple-pay/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:shop-160-1"}' where id = 291;
update build set data = '{"revision":"67f963125fa3d83c380decd43670ca722a1e7e35","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/feature%2FSHOP-160-apple-pay/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:shop-160-2"}' where id = 292;
update build set data = '{"revision":"079d9e8edaa4364f5311b347fc2bac980659566c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/feature%2FSHOP-160-apple-pay/3/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-payment:shop-160-3"}' where id = 293;
update build set data = '{"revision":"7a3921cb07fa60df6d7901885e1b7eca6bc3d5e6","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/feature%2FSHOP-160-apple-pay/4/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-payment:shop-160-4"}' where id = 294;
update build set data = '{"revision":"2bd1933aeb4b79b3a0962bd2bf10957afcb4550b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/feature%2FSHOP-160-apple-pay/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:shop-160-5"}' where id = 295;
update build set data = '{"revision":"7d837e692ae4aa1a040001ae06c66e5ead00a098","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/feature%2FSHOP-160-apple-pay/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:shop-160-6"}' where id = 296;
update build set data = '{"revision":"5f1934c6695907d8d6966a099f3403dfb1c7d495","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/feature%2FSHOP-160-apple-pay/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:shop-160-7"}' where id = 297;
update build set data = '{"revision":"5c239aedb0935717fe2bcfbd650a0f251abfb22a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/feature%2FSHOP-166-paypal-refunds/1/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-payment:shop-166-1"}' where id = 298;
update build set data = '{"revision":"62340556d61fe13829627f98e89fa1dde560066e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/feature%2FSHOP-166-paypal-refunds/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:shop-166-2"}' where id = 299;
update build set data = '{"revision":"4ab674208f04b616f74a5d10ea2a8994faa3daf5","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/feature%2FSHOP-166-paypal-refunds/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:shop-166-3"}' where id = 300;
update build set data = '{"revision":"f2ceeeee9f24448985743425c5a8d0f23a71adc4","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/bugfix%2FSHOP-171-3ds-timeout/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:shop-171-1"}' where id = 301;
update build set data = '{"revision":"744ff768e777ab24df1e95d049714b538417fd3a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-payment/job/bugfix%2FSHOP-171-3ds-timeout/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-payment:shop-171-2"}' where id = 302;
update build set data = '{"revision":"ddb47b92e387c2f48e7859f360d4eebb96e0ce61","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/1/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-customer:1"}' where id = 303;
update build set data = '{"revision":"0c407105af6cf4794d2aa886b19a83fbc509142c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:2"}' where id = 304;
update build set data = '{"revision":"237e52b9482f9155f7e2e5ea59997a5b77430c2f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:3"}' where id = 305;
update build set data = '{"revision":"4d57a967c46480ea196d1ffadb500d1380c9326e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:4"}' where id = 306;
update build set data = '{"revision":"fe293c5edb1834e341f2c10a0f60b9140283b2a6","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:5"}' where id = 307;
update build set data = '{"revision":"3f27f42ae9c025da8e29e043c7dca79baa5bdb1b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:6"}' where id = 308;
update build set data = '{"revision":"02a285bd8a25c29c767ae1927e51a98f205c49ed","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:7"}' where id = 309;
update build set data = '{"revision":"39d3b460a3a0603536bc1c062a093a287d497f8f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/8/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:8"}' where id = 310;
update build set data = '{"revision":"7ae472b57e96e6bff40e231b9f5af097b0d2735e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:9"}' where id = 311;
update build set data = '{"revision":"130083cd01845b11f2233378cb461334f5893922","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/10/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:10"}' where id = 312;
update build set data = '{"revision":"e9a4c093dd8b92edce9bac398caafa087798c607","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/11/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:11"}' where id = 313;
update build set data = '{"revision":"3809dfa82893f9c389ab0e8d5544547e5a397baf","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/12/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:12"}' where id = 314;
update build set data = '{"revision":"3c81630271b03233ffbc1af5a5ac2e99de992d53","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/13/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:13"}' where id = 315;
update build set data = '{"revision":"776044b2fdf2070de70dcb71a86c5a11c5f3f3e9","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/14/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:14","release.version":"2026.10.0","release.name":"Amber-Anchor","release.date":"2026-10-05"}' where id = 316;
update build set data = '{"revision":"677ab0cca42e917065e40b5877e0ddc96ef649d0","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/15/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:15"}' where id = 317;
update build set data = '{"revision":"89e30870d1d04778e0a70bb0ad12fb16d5c534d4","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/16/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-customer:16"}' where id = 318;
update build set data = '{"revision":"48f4bc24f4309d355d3210affa14f0a5ba09a001","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/17/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:17"}' where id = 319;
update build set data = '{"revision":"7d316b0c6ba3d13ae212994ac0583b8fcc73430a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/18/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:18"}' where id = 320;
update build set data = '{"revision":"1230ed13868f42ab7e4acaa3560b39716f3fde6a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/19/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:19","release.version":"2026.10.1","release.name":"Brisk-Badger","release.date":"2026-10-19"}' where id = 321;
update build set data = '{"revision":"c4ade01e9f12c81e1d78cc86d80ea27d4b8b044e","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/20/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:20"}' where id = 322;
update build set data = '{"revision":"3772eb8131dca8b961f6edfcafc84c5a99466072","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/21/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:21"}' where id = 323;
update build set data = '{"revision":"e961da392969cae86297acbe1bf5b765674641c5","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/22/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:22"}' where id = 324;
update build set data = '{"revision":"bc16e6caef1a8900539282e06fa7989bec0b37a2","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/23/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:23","release.version":"2026.11.0","release.name":"Cosmic-Cactus","release.date":"2026-11-09"}' where id = 325;
update build set data = '{"revision":"f883fcfbbee9f613457e1d07e427ae0203cb1307","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/24/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-customer:24"}' where id = 326;
update build set data = '{"revision":"03602e7f2a1c75db4d787d0db09f6a8d508eeffc","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/main/25/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:25"}' where id = 327;
update build set data = '{"revision":"bacd21d9017d26d0c81d53387f6750b64cd9181a","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-145-wishlist/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-145-1"}' where id = 328;
update build set data = '{"revision":"71da92eba1def9752d2bcf4dc49e89d4cf68bfac","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-145-wishlist/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-145-2"}' where id = 329;
update build set data = '{"revision":"f7b0e460afe845e001fce0a3dfb7cec91896abd1","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-145-wishlist/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-145-3"}' where id = 330;
update build set data = '{"revision":"4ba900856353b569670d85420c15b1e7fadd3821","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-145-wishlist/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-145-4"}' where id = 331;
update build set data = '{"revision":"dccd1e9b63909fb4034e5c0f3b05d05c47067a75","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-145-wishlist/5/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-145-5"}' where id = 332;
update build set data = '{"revision":"2f8f3ab9701d9e33e6327f977d928f1d1f4cbd01","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-145-wishlist/6/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-145-6"}' where id = 333;
update build set data = '{"revision":"b917887296bd0c9ae0f44c6ece307f0aa5a2828c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-158-gdpr-data-export/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-158-1"}' where id = 334;
update build set data = '{"revision":"988f9f810bfc07af32d9c0fa38f3ea28694f2567","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-158-gdpr-data-export/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-158-2"}' where id = 335;
update build set data = '{"revision":"637f27edcd1ec214b6dabe5bfcbf8c2d5072f7f7","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-158-gdpr-data-export/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-158-3"}' where id = 336;
update build set data = '{"revision":"0a0baead91b27e9a7b362e6d474b5ba6d846e7a8","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-158-gdpr-data-export/4/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-158-4"}' where id = 337;
update build set data = '{"revision":"126398b112d82268e8d130b7c1380dd9b06052e7","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-158-gdpr-data-export/5/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-158-5"}' where id = 338;
update build set data = '{"revision":"8a670b3ec5fc7c91d4210bcf8cc2992548125d29","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-109-social-login/1/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-109-1"}' where id = 339;
update build set data = '{"revision":"fa170bd2350fd13d8c5f7b09cf1a69905f59093b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-109-social-login/2/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-109-2"}' where id = 340;
update build set data = '{"revision":"2ea776eb0612fc53e445d304706dc6d307555a60","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-109-social-login/3/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-109-3"}' where id = 341;
update build set data = '{"revision":"bfa81f4806122c1fc4b08f237d382edac012087f","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-109-social-login/4/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-109-4"}' where id = 342;
update build set data = '{"revision":"6407579560765eca17dffc7b39ca96ef6b5e8246","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-109-social-login/5/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-109-5"}' where id = 343;
update build set data = '{"revision":"96ba900db34cd7547568bbd40ea7f71381da2053","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-109-social-login/6/","integration-test":"broken","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-109-6"}' where id = 344;
update build set data = '{"revision":"9e5b50e753353941fdbf52c1d46df79590dd539c","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-109-social-login/7/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-109-7"}' where id = 345;
update build set data = '{"revision":"7cbc487e81b4cd55670e9af42935bbb5a791dccb","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-109-social-login/8/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-109-8"}' where id = 346;
update build set data = '{"revision":"88b3bda38baf65c4c6672c2e44fa81974f3c8d18","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-109-social-login/9/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-109-9"}' where id = 347;
update build set data = '{"revision":"1084219a567d1e9afbc7baf1b1b2b5360535812b","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-109-social-login/10/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-109-10"}' where id = 348;
update build set data = '{"revision":"678d32c9c3419463647683eb89dfb7f9f3e85e63","jenkins-build":"https://ci.shiny-shop.example/job/shiny-shop-customer/job/feature%2FSHOP-109-social-login/11/","integration-test":"ok","docker-image":"registry.shiny-shop.example/shiny-shop-customer:shop-109-11"}' where id = 349;

-- environments
INSERT INTO build_set_template (id, name, team_id)
VALUES
       (1, 'shiny-shop-latest', 9001),
       (2, 'shiny-shop-staging', 9001),
       (3, 'shiny-shop-release-2026.11.0', 9001),
       (4, 'feature SHOP-161 guest checkout', 9001),
       (5, 'feature SHOP-142 bundle discounts', 9001);

INSERT INTO build_template (id, branch, project, build_set_template_id, build_number, team_id)
VALUES
       (1, 'main', 'shiny-shop-storefront', 1, NULL, 9001),
       (2, 'main', 'shiny-shop-offerservice', 1, NULL, 9001),
       (3, 'main', 'shiny-shop-cart', 1, NULL, 9001),
       (4, 'main', 'shiny-shop-checkout', 1, NULL, 9001),
       (5, 'main', 'shiny-shop-payment', 1, NULL, 9001),
       (6, 'main', 'shiny-shop-customer', 1, NULL, 9001),
       (7, 'main', 'shiny-shop-storefront', 2, NULL, 9001),
       (8, 'main', 'shiny-shop-offerservice', 2, NULL, 9001),
       (9, 'main', 'shiny-shop-cart', 2, NULL, 9001),
       (10, 'main', 'shiny-shop-checkout', 2, NULL, 9001),
       (11, 'main', 'shiny-shop-payment', 2, NULL, 9001),
       (12, 'main', 'shiny-shop-customer', 2, NULL, 9001),
       (13, 'main', 'shiny-shop-storefront', 3, 44, 9001),
       (14, 'main', 'shiny-shop-offerservice', 3, 33, 9001),
       (15, 'main', 'shiny-shop-cart', 3, 27, 9001),
       (16, 'main', 'shiny-shop-checkout', 3, 38, 9001),
       (17, 'main', 'shiny-shop-payment', 3, 30, 9001),
       (18, 'main', 'shiny-shop-customer', 3, 23, 9001),
       (19, 'feature/SHOP-161-guest-checkout', 'shiny-shop-storefront', 4, NULL, 9001),
       (20, 'main', 'shiny-shop-offerservice', 4, NULL, 9001),
       (21, 'main', 'shiny-shop-cart', 4, NULL, 9001),
       (22, 'feature/SHOP-161-guest-checkout', 'shiny-shop-checkout', 4, NULL, 9001),
       (23, 'main', 'shiny-shop-payment', 4, NULL, 9001),
       (24, 'main', 'shiny-shop-customer', 4, NULL, 9001),
       (25, 'feature/SHOP-142-bundle-discounts', 'shiny-shop-storefront', 5, NULL, 9001),
       (26, 'feature/SHOP-142-bundle-discounts', 'shiny-shop-offerservice', 5, NULL, 9001),
       (27, 'main', 'shiny-shop-cart', 5, NULL, 9001),
       (28, 'main', 'shiny-shop-checkout', 5, NULL, 9001),
       (29, 'main', 'shiny-shop-payment', 5, NULL, 9001),
       (30, 'main', 'shiny-shop-customer', 5, NULL, 9001);

-- the data the selected builds of the templates must contain
update build_template set data = '{"integration-test":"ok"}' where id = 7;
update build_template set data = '{"integration-test":"ok"}' where id = 8;
update build_template set data = '{"integration-test":"ok"}' where id = 9;
update build_template set data = '{"integration-test":"ok"}' where id = 10;
update build_template set data = '{"integration-test":"ok"}' where id = 11;
update build_template set data = '{"integration-test":"ok"}' where id = 12;

-- servers and deployments
INSERT INTO server (id, name, nick_name, description, team_id)
VALUES
       (1, 'dev-1', 'Dev', 'Development cluster, deployed on every green main build', 9001),
       (2, 'qa-feature-1', 'QA Feature 1', 'Feature test environment, currently SHOP-161 guest checkout', 9001),
       (3, 'qa-feature-2', 'QA Feature 2', 'Feature test environment, currently SHOP-142 bundle discounts', 9001),
       (4, 'staging', 'Staging', 'Pre-production, mirrors prod configuration', 9001),
       (5, 'prod-eu-1', 'Prod EU (Frankfurt)', 'Production, primary region', 9001),
       (6, 'prod-eu-2', 'Prod EU (Dublin)', 'Production, secondary region', 9001);

INSERT INTO deployment (id, deployed_at, server_id, team_id)
VALUES
       (1, NOW() - INTERVAL '734 hours', 1, 9001),
       (2, NOW() - INTERVAL '726 hours', 1, 9001),
       (3, NOW() - INTERVAL '723 hours', 4, 9001),
       (4, NOW() - INTERVAL '710 hours', 1, 9001),
       (5, NOW() - INTERVAL '702 hours', 1, 9001),
       (6, NOW() - INTERVAL '638 hours', 1, 9001),
       (7, NOW() - INTERVAL '630 hours', 1, 9001),
       (8, NOW() - INTERVAL '614 hours', 1, 9001),
       (9, NOW() - INTERVAL '606 hours', 1, 9001),
       (10, NOW() - INTERVAL '590 hours', 1, 9001),
       (11, NOW() - INTERVAL '582 hours', 1, 9001),
       (12, NOW() - INTERVAL '566 hours', 1, 9001),
       (13, NOW() - INTERVAL '558 hours', 1, 9001),
       (14, NOW() - INTERVAL '555 hours', 4, 9001),
       (15, NOW() - INTERVAL '542 hours', 1, 9001),
       (16, NOW() - INTERVAL '534 hours', 1, 9001),
       (17, NOW() - INTERVAL '470 hours', 1, 9001),
       (18, NOW() - INTERVAL '462 hours', 1, 9001),
       (19, NOW() - INTERVAL '446 hours', 1, 9001),
       (20, NOW() - INTERVAL '438 hours', 1, 9001),
       (21, NOW() - INTERVAL '422 hours', 1, 9001),
       (22, NOW() - INTERVAL '414 hours', 1, 9001),
       (23, NOW() - INTERVAL '398 hours', 1, 9001),
       (24, NOW() - INTERVAL '390 hours', 1, 9001),
       (25, NOW() - INTERVAL '387 hours', 4, 9001),
       (26, NOW() - INTERVAL '374 hours', 1, 9001),
       (27, NOW() - INTERVAL '366 hours', 1, 9001),
       (28, NOW() - INTERVAL '338 hours', 5, 9001),
       (29, NOW() - INTERVAL '337 hours', 6, 9001),
       (30, NOW() - INTERVAL '302 hours', 1, 9001),
       (31, NOW() - INTERVAL '299 hours', 3, 9001),
       (32, NOW() - INTERVAL '298 hours', 2, 9001),
       (33, NOW() - INTERVAL '294 hours', 1, 9001),
       (34, NOW() - INTERVAL '278 hours', 1, 9001),
       (35, NOW() - INTERVAL '270 hours', 1, 9001),
       (36, NOW() - INTERVAL '254 hours', 1, 9001),
       (37, NOW() - INTERVAL '251 hours', 3, 9001),
       (38, NOW() - INTERVAL '250 hours', 2, 9001),
       (39, NOW() - INTERVAL '246 hours', 1, 9001),
       (40, NOW() - INTERVAL '230 hours', 1, 9001),
       (41, NOW() - INTERVAL '222 hours', 1, 9001),
       (42, NOW() - INTERVAL '219 hours', 4, 9001),
       (43, NOW() - INTERVAL '206 hours', 1, 9001),
       (44, NOW() - INTERVAL '203 hours', 3, 9001),
       (45, NOW() - INTERVAL '202 hours', 2, 9001),
       (46, NOW() - INTERVAL '198 hours', 1, 9001),
       (47, NOW() - INTERVAL '155 hours', 3, 9001),
       (48, NOW() - INTERVAL '154 hours', 2, 9001),
       (49, NOW() - INTERVAL '134 hours', 1, 9001),
       (50, NOW() - INTERVAL '126 hours', 1, 9001),
       (51, NOW() - INTERVAL '110 hours', 1, 9001),
       (52, NOW() - INTERVAL '107 hours', 3, 9001),
       (53, NOW() - INTERVAL '106 hours', 2, 9001),
       (54, NOW() - INTERVAL '102 hours', 1, 9001),
       (55, NOW() - INTERVAL '86 hours', 1, 9001),
       (56, NOW() - INTERVAL '78 hours', 1, 9001),
       (57, NOW() - INTERVAL '62 hours', 1, 9001),
       (58, NOW() - INTERVAL '59 hours', 3, 9001),
       (59, NOW() - INTERVAL '58 hours', 2, 9001),
       (60, NOW() - INTERVAL '54 hours', 1, 9001),
       (61, NOW() - INTERVAL '51 hours', 4, 9001),
       (62, NOW() - INTERVAL '38 hours', 1, 9001),
       (63, NOW() - INTERVAL '30 hours', 1, 9001);

INSERT INTO deployed_builds(deployment_id, build_id)
VALUES
       (1, 26),
       (1, 100),
       (1, 158),
       (1, 211),
       (1, 275),
       (1, 315),
       (2, 26),
       (2, 101),
       (2, 158),
       (2, 211),
       (2, 275),
       (2, 316),
       (3, 26),
       (3, 101),
       (3, 158),
       (3, 212),
       (3, 275),
       (3, 316),
       (4, 26),
       (4, 101),
       (4, 158),
       (4, 212),
       (4, 275),
       (4, 316),
       (5, 27),
       (5, 101),
       (5, 158),
       (5, 212),
       (5, 275),
       (5, 316),
       (6, 29),
       (6, 102),
       (6, 159),
       (6, 213),
       (6, 277),
       (6, 317),
       (7, 29),
       (7, 103),
       (7, 160),
       (7, 214),
       (7, 277),
       (7, 317),
       (8, 29),
       (8, 103),
       (8, 160),
       (8, 214),
       (8, 277),
       (8, 317),
       (9, 30),
       (9, 103),
       (9, 160),
       (9, 214),
       (9, 277),
       (9, 317),
       (10, 30),
       (10, 104),
       (10, 160),
       (10, 215),
       (10, 278),
       (10, 318),
       (11, 30),
       (11, 104),
       (11, 160),
       (11, 215),
       (11, 278),
       (11, 318),
       (12, 31),
       (12, 104),
       (12, 161),
       (12, 215),
       (12, 278),
       (12, 318),
       (13, 31),
       (13, 104),
       (13, 161),
       (13, 216),
       (13, 278),
       (13, 318),
       (14, 29),
       (14, 105),
       (14, 161),
       (14, 216),
       (14, 279),
       (14, 317),
       (15, 31),
       (15, 105),
       (15, 161),
       (15, 216),
       (15, 279),
       (15, 318),
       (16, 32),
       (16, 105),
       (16, 161),
       (16, 216),
       (16, 279),
       (16, 319),
       (17, 34),
       (17, 106),
       (17, 162),
       (17, 218),
       (17, 280),
       (17, 320),
       (18, 34),
       (18, 107),
       (18, 163),
       (18, 218),
       (18, 280),
       (18, 320),
       (19, 34),
       (19, 107),
       (19, 163),
       (19, 218),
       (19, 281),
       (19, 320),
       (20, 35),
       (20, 107),
       (20, 163),
       (20, 219),
       (20, 281),
       (20, 320),
       (21, 35),
       (21, 107),
       (21, 163),
       (21, 219),
       (21, 281),
       (21, 320),
       (22, 35),
       (22, 108),
       (22, 163),
       (22, 219),
       (22, 281),
       (22, 320),
       (23, 36),
       (23, 108),
       (23, 164),
       (23, 220),
       (23, 282),
       (23, 321),
       (24, 36),
       (24, 108),
       (24, 164),
       (24, 220),
       (24, 282),
       (24, 321),
       (25, 36),
       (25, 107),
       (25, 164),
       (25, 218),
       (25, 282),
       (25, 321),
       (26, 37),
       (26, 108),
       (26, 164),
       (26, 220),
       (26, 282),
       (26, 321),
       (27, 37),
       (27, 109),
       (27, 164),
       (27, 221),
       (27, 282),
       (27, 321),
       (28, 44),
       (28, 114),
       (28, 169),
       (28, 227),
       (28, 287),
       (28, 325),
       (29, 44),
       (29, 114),
       (29, 169),
       (29, 227),
       (29, 287),
       (29, 325),
       (30, 39),
       (30, 110),
       (30, 165),
       (30, 222),
       (30, 284),
       (30, 322),
       (31, 49),
       (31, 119),
       (31, 146),
       (31, 195),
       (31, 262),
       (31, 306),
       (32, 59),
       (32, 86),
       (32, 146),
       (32, 232),
       (32, 262),
       (32, 306),
       (33, 39),
       (33, 110),
       (33, 166),
       (33, 222),
       (33, 284),
       (33, 322),
       (34, 39),
       (34, 111),
       (34, 166),
       (34, 223),
       (34, 284),
       (34, 323),
       (35, 40),
       (35, 111),
       (35, 166),
       (35, 223),
       (35, 284),
       (35, 323),
       (36, 40),
       (36, 111),
       (36, 166),
       (36, 223),
       (36, 285),
       (36, 323),
       (37, 51),
       (37, 120),
       (37, 150),
       (37, 201),
       (37, 266),
       (37, 309),
       (38, 60),
       (38, 91),
       (38, 150),
       (38, 234),
       (38, 266),
       (38, 309),
       (39, 41),
       (39, 111),
       (39, 166),
       (39, 224),
       (39, 285),
       (39, 323),
       (40, 41),
       (40, 112),
       (40, 167),
       (40, 224),
       (40, 285),
       (40, 323),
       (41, 41),
       (41, 112),
       (41, 167),
       (41, 224),
       (41, 285),
       (41, 323),
       (42, 42),
       (42, 111),
       (42, 167),
       (42, 224),
       (42, 286),
       (42, 324),
       (43, 42),
       (43, 112),
       (43, 167),
       (43, 225),
       (43, 286),
       (43, 324),
       (44, 52),
       (44, 122),
       (44, 154),
       (44, 207),
       (44, 271),
       (44, 313),
       (45, 62),
       (45, 96),
       (45, 154),
       (45, 236),
       (45, 271),
       (45, 313),
       (46, 42),
       (46, 112),
       (46, 167),
       (46, 225),
       (46, 286),
       (46, 324),
       (47, 53),
       (47, 123),
       (47, 159),
       (47, 212),
       (47, 276),
       (47, 316),
       (48, 64),
       (48, 102),
       (48, 159),
       (48, 238),
       (48, 276),
       (48, 316),
       (49, 44),
       (49, 114),
       (49, 168),
       (49, 226),
       (49, 287),
       (49, 325),
       (50, 44),
       (50, 114),
       (50, 169),
       (50, 227),
       (50, 287),
       (50, 325),
       (51, 44),
       (51, 114),
       (51, 169),
       (51, 227),
       (51, 288),
       (51, 325),
       (52, 54),
       (52, 125),
       (52, 163),
       (52, 218),
       (52, 281),
       (52, 320),
       (53, 66),
       (53, 107),
       (53, 163),
       (53, 240),
       (53, 281),
       (53, 320),
       (54, 45),
       (54, 115),
       (54, 169),
       (54, 227),
       (54, 288),
       (54, 325),
       (55, 45),
       (55, 115),
       (55, 169),
       (55, 228),
       (55, 288),
       (55, 326),
       (56, 46),
       (56, 115),
       (56, 170),
       (56, 228),
       (56, 288),
       (56, 326),
       (57, 46),
       (57, 115),
       (57, 170),
       (57, 228),
       (57, 289),
       (57, 326),
       (58, 56),
       (58, 126),
       (58, 167),
       (58, 224),
       (58, 285),
       (58, 323),
       (59, 67),
       (59, 112),
       (59, 167),
       (59, 242),
       (59, 285),
       (59, 323),
       (60, 46),
       (60, 116),
       (60, 170),
       (60, 229),
       (60, 289),
       (60, 326),
       (61, 47),
       (61, 116),
       (61, 170),
       (61, 229),
       (61, 289),
       (61, 325),
       (62, 47),
       (62, 116),
       (62, 170),
       (62, 229),
       (62, 289),
       (62, 326),
       (63, 47),
       (63, 116),
       (63, 170),
       (63, 229),
       (63, 289),
       (63, 326);

-- the data of the deployments
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/36334e5a-b1da-3345-12cd-4e11f8ff59a7/"}' where id = 1;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/1734148b-0f92-41c6-18bc-f980534b297c/"}' where id = 2;
update deployment set data = '{"part-of-build-set":"shiny-shop-staging","deploy-job":"https://ci.shiny-shop.example/job/deploy-staging/c8c82752-ed8c-97da-4da7-5ce3a24d4168/"}' where id = 3;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/beef56b5-3b2c-f3d2-418d-32910ac9168b/"}' where id = 4;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/8522142b-7130-ff49-bdda-5cad094e869c/"}' where id = 5;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/ad810d35-d52f-7994-4e4b-ac68c1eb304c/"}' where id = 6;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/cff7af5d-3453-6d58-50fb-fc69a66be077/"}' where id = 7;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/e5636614-afca-1930-a82c-7ba64c5cb8d2/"}' where id = 8;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/592a8e3e-ca55-88af-5302-8ced2dec7b94/"}' where id = 9;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/821b6adf-5778-1a49-bf33-09b7fc32c05e/"}' where id = 10;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/5cf2cc79-e7bb-5fb0-cc14-a7e8600b050a/"}' where id = 11;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/a402080c-0e59-9a34-acbe-d1f1f49b9b84/"}' where id = 12;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/a3237a41-97a3-3503-40ce-a3dfd513ffff/"}' where id = 13;
update deployment set data = '{"part-of-build-set":"shiny-shop-staging","deploy-job":"https://ci.shiny-shop.example/job/deploy-staging/06e4aef3-1142-877b-0abc-9ec9ed1e6027/"}' where id = 14;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/4e0f9558-f90d-3cd4-b166-76baddaa5658/"}' where id = 15;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/74e51825-c9b7-a88c-76b2-34a43a358e8b/"}' where id = 16;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/c9f56525-7809-809c-fdae-36bcfe01ec97/"}' where id = 17;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/d44947b7-a798-d097-d67f-13cbb24b38dd/"}' where id = 18;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/376349d3-1a9e-58ed-04a3-4c917a355ff9/"}' where id = 19;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/7f75d988-b13c-69a1-4a2d-9ab0614b0149/"}' where id = 20;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/9e6f5274-a778-fb78-6d7d-431aa1a724a7/"}' where id = 21;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/3daef670-8249-76cc-f9a1-af2f3532d99a/"}' where id = 22;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/0698ec53-2f4c-a432-0696-56adb1a6e2a0/"}' where id = 23;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/539dae26-2db9-e342-da46-b4b056ef556f/"}' where id = 24;
update deployment set data = '{"part-of-build-set":"shiny-shop-staging","deploy-job":"https://ci.shiny-shop.example/job/deploy-staging/d0964a68-0332-8ffa-1340-6a63bc3395e9/"}' where id = 25;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/036ed41a-7960-3550-702e-491cb71114ce/"}' where id = 26;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/332fe8c0-e6b3-a40b-d160-6ad585373656/"}' where id = 27;
update deployment set data = '{"part-of-build-set":"shiny-shop-release-2026.11.0","deploy-job":"https://ci.shiny-shop.example/job/deploy-prod-eu-1/e9750b87-fefa-1f3d-c2c7-285f7cf604c8/"}' where id = 28;
update deployment set data = '{"part-of-build-set":"shiny-shop-release-2026.11.0","deploy-job":"https://ci.shiny-shop.example/job/deploy-prod-eu-2/9bbdea8f-8d24-88c4-fec9-8ff33ad3df79/"}' where id = 29;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/c1d22ec1-a94d-1159-ab39-9041df4ca915/"}' where id = 30;
update deployment set data = '{"part-of-build-set":"feature SHOP-142 bundle discounts","deploy-job":"https://ci.shiny-shop.example/job/deploy-qa-feature-2/6cab3e60-818c-fb86-249b-104473712d6a/"}' where id = 31;
update deployment set data = '{"part-of-build-set":"feature SHOP-161 guest checkout","deploy-job":"https://ci.shiny-shop.example/job/deploy-qa-feature-1/fb653aa9-9c76-a56a-811d-80955baedd87/"}' where id = 32;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/decb0c4d-0000-96fd-2fd0-906989abc23f/"}' where id = 33;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/4c0a5616-44d9-bd14-94ac-06ed9e0cc67b/"}' where id = 34;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/0417d1c6-7064-e485-9202-ed34090fe971/"}' where id = 35;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/5d16211d-5575-c5d8-f74a-56e5cdc3db6d/"}' where id = 36;
update deployment set data = '{"part-of-build-set":"feature SHOP-142 bundle discounts","deploy-job":"https://ci.shiny-shop.example/job/deploy-qa-feature-2/9aa57037-e0f8-081e-6c1b-3ac0fcb65873/"}' where id = 37;
update deployment set data = '{"part-of-build-set":"feature SHOP-161 guest checkout","deploy-job":"https://ci.shiny-shop.example/job/deploy-qa-feature-1/f6c677f3-0f47-1c41-9a88-5a9bab10d2f7/"}' where id = 38;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/9a15e387-c726-cde9-9854-2baf071683c3/"}' where id = 39;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/041b54c7-2a2a-3d91-38df-d2f378c546b7/"}' where id = 40;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/2254bf94-a916-5760-f3e9-b5ffbe0f3ef0/"}' where id = 41;
update deployment set data = '{"part-of-build-set":"shiny-shop-staging","deploy-job":"https://ci.shiny-shop.example/job/deploy-staging/ecb8c161-9df5-a071-3e48-aa7a5eee6f82/"}' where id = 42;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/17d745be-e236-db60-07e2-962cd6175ea9/"}' where id = 43;
update deployment set data = '{"part-of-build-set":"feature SHOP-142 bundle discounts","deploy-job":"https://ci.shiny-shop.example/job/deploy-qa-feature-2/36f0eb97-236a-6398-eb27-43d775552539/"}' where id = 44;
update deployment set data = '{"part-of-build-set":"feature SHOP-161 guest checkout","deploy-job":"https://ci.shiny-shop.example/job/deploy-qa-feature-1/32946ffb-acd1-44d4-abd7-2c54c0fa108a/"}' where id = 45;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/77ae1175-a219-548e-259a-86f1c9727c6f/"}' where id = 46;
update deployment set data = '{"part-of-build-set":"feature SHOP-142 bundle discounts","deploy-job":"https://ci.shiny-shop.example/job/deploy-qa-feature-2/caa92d32-19c5-fa26-0e94-10e63dc702bd/"}' where id = 47;
update deployment set data = '{"part-of-build-set":"feature SHOP-161 guest checkout","deploy-job":"https://ci.shiny-shop.example/job/deploy-qa-feature-1/5697d114-f7be-cd9c-24a0-aa0fc59395b3/"}' where id = 48;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/d15f04d0-c69e-d94b-9065-57ce0c2b275e/"}' where id = 49;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/f64f1e24-126c-6d5b-a6db-8019634001df/"}' where id = 50;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/97ad490c-54ce-0418-0e71-37757807e68b/"}' where id = 51;
update deployment set data = '{"part-of-build-set":"feature SHOP-142 bundle discounts","deploy-job":"https://ci.shiny-shop.example/job/deploy-qa-feature-2/e5193d1f-7435-3ca4-5d8c-f74a0f12dd94/"}' where id = 52;
update deployment set data = '{"part-of-build-set":"feature SHOP-161 guest checkout","deploy-job":"https://ci.shiny-shop.example/job/deploy-qa-feature-1/f824b06b-5ec7-e393-3966-fdd04705c862/"}' where id = 53;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/26ab3763-66b9-b374-07ad-4e58ef8493da/"}' where id = 54;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/65d48ee0-64b6-29d6-36d7-5a82160e669e/"}' where id = 55;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/5718b690-82a4-e1f8-7700-4e82bde459d5/"}' where id = 56;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/88664b4d-50e7-35ff-8307-dcc7464a237c/"}' where id = 57;
update deployment set data = '{"part-of-build-set":"feature SHOP-142 bundle discounts","deploy-job":"https://ci.shiny-shop.example/job/deploy-qa-feature-2/54634827-9341-01e5-7ef3-927a1b13cdec/"}' where id = 58;
update deployment set data = '{"part-of-build-set":"feature SHOP-161 guest checkout","deploy-job":"https://ci.shiny-shop.example/job/deploy-qa-feature-1/87707edd-8e7e-2eb0-3583-4f3b62d20fee/"}' where id = 59;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/aba0b9a1-3789-7675-34bf-ef7ea611a1ac/"}' where id = 60;
update deployment set data = '{"part-of-build-set":"shiny-shop-staging","deploy-job":"https://ci.shiny-shop.example/job/deploy-staging/33122675-f930-499f-d3ac-a07726cc42f0/"}' where id = 61;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/e28899ac-7291-04b9-5786-9338a99ab1c4/"}' where id = 62;
update deployment set data = '{"part-of-build-set":"shiny-shop-latest","deploy-job":"https://ci.shiny-shop.example/job/deploy-dev-1/adecf50c-318e-6082-9c6f-2e9f368c9e20/"}' where id = 63;
