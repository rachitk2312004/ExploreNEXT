-- Demo approved partner + inventory (development)

INSERT INTO partners (
    id, user_id, business_name, partner_type, contact_email, contact_phone,
    address_line1, city, state, country, status, created_at, updated_at, deleted
) VALUES (
    'a0000000-0000-4000-8000-000000000001',
    'b0000000-0000-4000-8000-000000000001',
    'Himalayan Heights Hotel',
    'HOTEL_OWNER',
    'partner@explorenext.demo',
    '+919999999999',
    'Mall Road', 'Manali', 'Himachal Pradesh', 'India',
    'APPROVED', NOW(), NOW(), FALSE
);

INSERT INTO inventories (
    id, partner_id, name, slug, description, inventory_type, status,
    city, state, country, address, latitude, longitude,
    base_price, currency, capacity, amenities, version,
    created_at, updated_at, deleted
) VALUES (
    'c0000000-0000-4000-8000-000000000001',
    'a0000000-0000-4000-8000-000000000001',
    'Deluxe Mountain View Room',
    'deluxe-mountain-view-manali',
    'Spacious room with valley views, WiFi, breakfast included.',
    'HOTEL_ROOM', 'ACTIVE',
    'Manali', 'Himachal Pradesh', 'India', 'Mall Road, Manali',
    32.2396, 77.1887,
    4500.00, 'INR', 2, 'WiFi,Breakfast,Heater', 0,
    NOW(), NOW(), FALSE
),
(
    'c0000000-0000-4000-8000-000000000002',
    'a0000000-0000-4000-8000-000000000001',
    'Royal Enfield 350 - Daily Rental',
    'royal-enfield-rental-manali',
    'Well-maintained bike for Manali exploration.',
    'BIKE_RENTAL', 'ACTIVE',
    'Manali', 'Himachal Pradesh', 'India', 'Old Manali',
    32.2500, 77.1900,
    1200.00, 'INR', 1, 'Helmet,Insurance', 0,
    NOW(), NOW(), FALSE
);

INSERT INTO inventory_media (id, inventory_id, media_url, media_type, public_id, display_order, created_at, updated_at, deleted)
VALUES
    (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000001', 'https://images.unsplash.com/photo-1566073771259-6a8506099945?w=800', 'IMAGE', 'seed-room-1', 0, NOW(), NOW(), FALSE),
    (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000002', 'https://images.unsplash.com/photo-1558981403-c5f9899a28bc?w=800', 'IMAGE', 'seed-bike-1', 0, NOW(), NOW(), FALSE);
