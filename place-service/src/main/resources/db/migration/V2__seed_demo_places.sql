-- Demo approved places for Manali (development / UI testing)

DO $$
DECLARE
    p_hidimba UUID := gen_random_uuid();
    p_solang UUID := gen_random_uuid();
    cat_temples UUID;
    cat_snow UUID;
    cat_treks UUID;
BEGIN
    SELECT id INTO cat_temples FROM categories WHERE slug = 'temples' LIMIT 1;
    SELECT id INTO cat_snow FROM categories WHERE slug = 'snow-activities' LIMIT 1;
    SELECT id INTO cat_treks FROM categories WHERE slug = 'treks' LIMIT 1;

    INSERT INTO places (
        id, name, slug, short_description, full_description,
        address, city, district, state, country,
        latitude, longitude, google_maps_link,
        status, verified, source,
        average_rating, total_reviews, family_friendly,
        created_at, updated_at, deleted
    ) VALUES (
        p_hidimba,
        'Hidimba Devi Temple',
        'hidimba-devi-temple-manali',
        'Ancient cedar forest temple dedicated to Hidimba.',
        'The Hidimba Devi Temple is a unique wooden temple in a cedar grove, one of Manali''s most visited spiritual landmarks.',
        'Hadimba Temple Road, Dhungri', 'Manali', 'Kullu', 'Himachal Pradesh', 'India',
        32.2485, 77.1892, 'https://maps.google.com/?q=Hidimba+Devi+Temple+Manali',
        'APPROVED', TRUE, 'ADMIN',
        4.6, 128, TRUE, NOW(), NOW(), FALSE
    ),
    (
        p_solang,
        'Solang Valley',
        'solang-valley-manali',
        'Adventure hub for skiing, paragliding, and zorbing.',
        'Solang Valley offers snow activities in winter and paragliding, zorbing, and ropeways year-round with stunning Himalayan views.',
        'Solang Valley Road', 'Manali', 'Kullu', 'Himachal Pradesh', 'India',
        32.3156, 77.1575, 'https://maps.google.com/?q=Solang+Valley',
        'APPROVED', TRUE, 'ADMIN',
        4.8, 256, TRUE, NOW(), NOW(), FALSE
    );

    INSERT INTO place_categories (place_id, category_id) VALUES
        (p_hidimba, cat_temples),
        (p_hidimba, cat_treks),
        (p_solang, cat_snow),
        (p_solang, cat_treks);

    INSERT INTO place_timings (id, place_id, opening_time, closing_time, recommended_duration, created_at, updated_at, deleted)
    VALUES
        (gen_random_uuid(), p_hidimba, '08:00', '18:00', '2 Hours', NOW(), NOW(), FALSE),
        (gen_random_uuid(), p_solang, '09:00', '17:00', 'Half Day', NOW(), NOW(), FALSE);

    INSERT INTO place_tickets (id, place_id, free_entry, currency, adult_price, child_price, created_at, updated_at, deleted)
    VALUES
        (gen_random_uuid(), p_hidimba, FALSE, 'INR', 50, 25, NOW(), NOW(), FALSE),
        (gen_random_uuid(), p_solang, FALSE, 'INR', 500, 300, NOW(), NOW(), FALSE);

    INSERT INTO place_media (id, place_id, media_url, media_type, public_id, display_order, created_at, updated_at, deleted)
    VALUES
        (gen_random_uuid(), p_hidimba, 'https://images.unsplash.com/photo-1605649487212-47bdab064df7?w=800', 'IMAGE', 'seed-hidimba-1', 0, NOW(), NOW(), FALSE),
        (gen_random_uuid(), p_solang, 'https://images.unsplash.com/photo-1506905925346-21bda4d32df4?w=800', 'IMAGE', 'seed-solang-1', 0, NOW(), NOW(), FALSE);
END $$;
