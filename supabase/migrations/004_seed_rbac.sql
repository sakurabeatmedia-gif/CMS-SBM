-- ============================================================================
-- NovelCMS: Default RBAC Seed, Site Settings Singleton, Menus & Content Keys
-- ============================================================================

INSERT INTO public.roles (slug, name, description, is_system) VALUES
    ('super_admin', 'Super Admin', 'Unrestricted full control over CMS, RBAC, system settings, and backups.', TRUE),
    ('admin', 'Admin', 'Full content, website, theme, SEO, and user management control.', TRUE),
    ('editor', 'Editor', 'Manage novels, chapters, authors, genres, pages, media, and comment moderation.', TRUE),
    ('author', 'Author', 'Create and edit novels, chapters, and upload chapter/cover media.', TRUE),
    ('reader', 'Reader', 'Standard website reader account without CMS access.', TRUE)
ON CONFLICT (slug) DO NOTHING;

INSERT INTO public.permissions (slug, name, category, description) VALUES
    ('manage_settings', 'Manage Site Settings', 'system', 'Edit global site settings, header/footer, menus, and announcements'),
    ('manage_homepage', 'Manage Homepage', 'website', 'Configure and reorder homepage sections'),
    ('manage_banners', 'Manage Banners', 'media', 'Create, schedule, reorder, and toggle banners'),
    ('manage_novels', 'Manage Novels', 'content', 'Create, edit, publish, and delete novels'),
    ('manage_chapters', 'Manage Chapters', 'content', 'Write, edit, publish, and schedule chapters'),
    ('manage_authors', 'Manage Authors', 'content', 'Manage author profiles and social links'),
    ('manage_genres', 'Manage Genres & Categories', 'content', 'Create, reorder, and toggle genres/categories'),
    ('manage_pages', 'Manage Pages', 'content', 'Manage static website pages (About, Terms, DMCA, FAQ)'),
    ('manage_users', 'Manage Users & Roles', 'users', 'Update user roles, activate/deactivate accounts, edit role permissions'),
    ('manage_comments', 'Moderate Comments', 'content', 'Approve, reject, mark spam, and delete reader comments'),
    ('manage_ads', 'Manage Advertisements', 'media', 'Configure ad slots, images, HTML, and schedules'),
    ('manage_media', 'Manage Media Library', 'media', 'Upload, rename, replace, and delete storage assets'),
    ('manage_seo', 'Manage SEO', 'seo', 'Configure global and per-entity SEO metadata'),
    ('manage_theme', 'Manage Theme & Custom Code', 'website', 'Customize website colors, radius, fonts, and custom CSS/HTML'),
    ('manage_backup', 'Manage Backup & Export', 'system', 'Export and import CMS configuration snapshots'),
    ('view_logs', 'View Activity Logs', 'system', 'Audit CMS actions and view revision history')
ON CONFLICT (slug) DO NOTHING;

-- Assign default permissions per role
INSERT INTO public.role_permissions (role_slug, permission_slug)
SELECT 'super_admin', slug FROM public.permissions
ON CONFLICT DO NOTHING;

INSERT INTO public.role_permissions (role_slug, permission_slug)
SELECT 'admin', slug FROM public.permissions
ON CONFLICT DO NOTHING;

INSERT INTO public.role_permissions (role_slug, permission_slug) VALUES
    ('editor', 'manage_novels'),
    ('editor', 'manage_chapters'),
    ('editor', 'manage_authors'),
    ('editor', 'manage_genres'),
    ('editor', 'manage_pages'),
    ('editor', 'manage_comments'),
    ('editor', 'manage_media'),
    ('editor', 'manage_banners'),
    ('editor', 'manage_seo'),
    ('editor', 'view_logs'),
    ('author', 'manage_novels'),
    ('author', 'manage_chapters'),
    ('author', 'manage_media')
ON CONFLICT DO NOTHING;

-- Singleton site_settings & seo_settings
INSERT INTO public.site_settings (singleton_key, site_name, tagline)
VALUES ('global', 'NovelVerse', 'Discover & Read Web Novels')
ON CONFLICT (singleton_key) DO NOTHING;

INSERT INTO public.seo_settings (singleton_key, site_title, meta_description)
VALUES ('global', 'NovelVerse — Read Web Novels Online', 'Explore thousands of serialized web novels across fantasy, sci-fi, romance, and litRPG.')
ON CONFLICT (singleton_key) DO NOTHING;

-- Default Key-Value Site Content
INSERT INTO public.site_content (content_key, content_value, content_group, description) VALUES
    ('homepage_title', 'Worlds Worth Getting Lost In', 'homepage', 'Main hero headline on the public website'),
    ('homepage_description', 'Daily chapter updates from curated fantasy, sci-fi, and cultivation authors.', 'homepage', 'Subheadline under the hero'),
    ('featured_title', 'Featured Originals', 'homepage', 'Section heading for featured novels'),
    ('latest_novels_title', 'Latest Updates', 'homepage', 'Section heading for recently updated novels'),
    ('popular_novels_title', 'Most Popular', 'homepage', 'Section heading for popular novels'),
    ('completed_novels_title', 'Completed Series', 'homepage', 'Section heading for finished novels'),
    ('footer_description', 'Your home for serialized fiction and immersive storytelling.', 'footer', 'Footer blurb under logo'),
    ('copyright_text', '© 2026 NovelVerse. All rights reserved.', 'footer', 'Copyright line in website footer'),
    ('login_text', 'Sign In', 'auth', 'Header login CTA label'),
    ('register_text', 'Create Account', 'auth', 'Header register CTA label'),
    ('search_placeholder', 'Search novels, authors, or tags...', 'header', 'Website search bar placeholder')
ON CONFLICT (content_key) DO NOTHING;

-- Default Header & Footer Menus
INSERT INTO public.menus (name, location, is_active) VALUES
    ('Primary Header Menu', 'header', TRUE),
    ('Footer Quick Links', 'footer', TRUE)
ON CONFLICT (location) DO NOTHING;

INSERT INTO public.menu_items (menu_id, label, url, icon, display_order, is_active)
SELECT m.id, v.label, v.url, v.icon, v.ord, TRUE
FROM public.menus m
CROSS JOIN (VALUES
    ('Home', '/', 'home', 1),
    ('Novels', '/novels', 'book', 2),
    ('Latest', '/latest', 'clock', 3),
    ('Popular', '/popular', 'flame', 4),
    ('Completed', '/completed', 'check', 5),
    ('Genres', '/genres', 'tag', 6)
) AS v(label, url, icon, ord)
WHERE m.location = 'header'
  AND NOT EXISTS (SELECT 1 FROM public.menu_items mi WHERE mi.menu_id = m.id);

-- ============================================================================
-- HOW TO PROMOTE YOUR FIRST SUPER ADMIN:
-- 1. Create a user in Supabase Dashboard -> Authentication -> Users (email + password)
-- 2. Run in SQL Editor:
--    UPDATE public.profiles SET role_slug = 'super_admin', is_active = TRUE
--    WHERE email = 'your-admin-email@example.com';
-- ============================================================================
