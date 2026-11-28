-- ============================================================================
-- NovelCMS: Zero-Trust Row Level Security (RLS) Policies
-- ============================================================================

-- Enable RLS on ALL tables
ALTER TABLE public.roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.role_permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.authors ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.genres ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.novels ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.chapters ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.media ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.banners ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.homepage_sections ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.homepage_section_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.site_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.site_content ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.menus ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.menu_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.pages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.advertisements ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.announcements ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.comments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.seo_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.activity_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.revisions ENABLE ROW LEVEL SECURITY;

-- ----------------------------------------------------------------------------
-- RBAC & Profiles
-- ----------------------------------------------------------------------------
CREATE POLICY "Staff read roles" ON public.roles
    FOR SELECT USING (public.is_cms_staff());
CREATE POLICY "Super admin manage roles" ON public.roles
    FOR ALL USING (public.has_permission('manage_users'))
    WITH CHECK (public.has_permission('manage_users'));

CREATE POLICY "Staff read permissions" ON public.permissions
    FOR SELECT USING (public.is_cms_staff());

CREATE POLICY "Staff read role_permissions" ON public.role_permissions
    FOR SELECT USING (public.is_cms_staff());
CREATE POLICY "Manage role_permissions" ON public.role_permissions
    FOR ALL USING (public.has_permission('manage_users'))
    WITH CHECK (public.has_permission('manage_users'));

CREATE POLICY "Users read own profile" ON public.profiles
    FOR SELECT USING (auth.uid() = id OR public.has_permission('manage_users') OR public.is_cms_staff());
CREATE POLICY "Users update own display fields" ON public.profiles
    FOR UPDATE USING (auth.uid() = id)
    WITH CHECK (auth.uid() = id AND role_slug = (SELECT role_slug FROM public.profiles WHERE id = auth.uid()));
CREATE POLICY "Admin manage user profiles" ON public.profiles
    FOR ALL USING (public.has_permission('manage_users'))
    WITH CHECK (public.has_permission('manage_users'));

-- ----------------------------------------------------------------------------
-- Authors, Genres, Categories
-- ----------------------------------------------------------------------------
CREATE POLICY "Public read active authors" ON public.authors
    FOR SELECT USING (is_active = TRUE OR public.has_permission('manage_authors'));
CREATE POLICY "CMS manage authors" ON public.authors
    FOR ALL USING (public.has_permission('manage_authors'))
    WITH CHECK (public.has_permission('manage_authors'));

CREATE POLICY "Public read active genres" ON public.genres
    FOR SELECT USING (is_active = TRUE OR public.has_permission('manage_genres'));
CREATE POLICY "CMS manage genres" ON public.genres
    FOR ALL USING (public.has_permission('manage_genres'))
    WITH CHECK (public.has_permission('manage_genres'));

CREATE POLICY "Public read active categories" ON public.categories
    FOR SELECT USING (is_active = TRUE OR public.has_permission('manage_genres'));
CREATE POLICY "CMS manage categories" ON public.categories
    FOR ALL USING (public.has_permission('manage_genres'))
    WITH CHECK (public.has_permission('manage_genres'));

-- ----------------------------------------------------------------------------
-- Novels & Chapters (Website reads ONLY published & scheduled <= NOW())
-- ----------------------------------------------------------------------------
CREATE POLICY "Website reads published novels" ON public.novels
    FOR SELECT USING (
        (publication_state = 'published' OR (publication_state = 'scheduled' AND published_at <= NOW()))
        OR public.has_permission('manage_novels')
    );
CREATE POLICY "CMS insert novels" ON public.novels
    FOR INSERT WITH CHECK (public.has_permission('manage_novels'));
CREATE POLICY "CMS update novels" ON public.novels
    FOR UPDATE USING (public.has_permission('manage_novels'))
    WITH CHECK (public.has_permission('manage_novels'));
CREATE POLICY "CMS delete novels" ON public.novels
    FOR DELETE USING (public.has_permission('manage_novels'));

CREATE POLICY "Website reads published chapters" ON public.chapters
    FOR SELECT USING (
        ((status = 'published' OR (status = 'scheduled' AND published_at <= NOW()))
         AND EXISTS (
             SELECT 1 FROM public.novels n
             WHERE n.id = chapters.novel_id
               AND (n.publication_state = 'published' OR (n.publication_state = 'scheduled' AND n.published_at <= NOW()))
         ))
        OR public.has_permission('manage_chapters')
    );
CREATE POLICY "CMS insert chapters" ON public.chapters
    FOR INSERT WITH CHECK (public.has_permission('manage_chapters'));
CREATE POLICY "CMS update chapters" ON public.chapters
    FOR UPDATE USING (public.has_permission('manage_chapters'))
    WITH CHECK (public.has_permission('manage_chapters'));
CREATE POLICY "CMS delete chapters" ON public.chapters
    FOR DELETE USING (public.has_permission('manage_chapters'));

-- ----------------------------------------------------------------------------
-- Media & Banners
-- ----------------------------------------------------------------------------
CREATE POLICY "CMS read media" ON public.media
    FOR SELECT USING (public.is_cms_staff());
CREATE POLICY "CMS manage media" ON public.media
    FOR ALL USING (public.has_permission('manage_media'))
    WITH CHECK (public.has_permission('manage_media'));

CREATE POLICY "Website reads active banners" ON public.banners
    FOR SELECT USING (
        (is_active = TRUE
         AND (start_date IS NULL OR start_date <= NOW())
         AND (end_date IS NULL OR end_date >= NOW()))
        OR public.has_permission('manage_banners')
    );
CREATE POLICY "CMS manage banners" ON public.banners
    FOR ALL USING (public.has_permission('manage_banners'))
    WITH CHECK (public.has_permission('manage_banners'));

-- ----------------------------------------------------------------------------
-- Homepage, Site Settings, Theme, Site Content
-- ----------------------------------------------------------------------------
CREATE POLICY "Website reads active homepage sections" ON public.homepage_sections
    FOR SELECT USING (is_active = TRUE OR public.has_permission('manage_homepage'));
CREATE POLICY "CMS manage homepage sections" ON public.homepage_sections
    FOR ALL USING (public.has_permission('manage_homepage'))
    WITH CHECK (public.has_permission('manage_homepage'));

CREATE POLICY "Website reads homepage section items" ON public.homepage_section_items
    FOR SELECT USING (TRUE);
CREATE POLICY "CMS manage homepage section items" ON public.homepage_section_items
    FOR ALL USING (public.has_permission('manage_homepage'))
    WITH CHECK (public.has_permission('manage_homepage'));

CREATE POLICY "Website reads site_settings" ON public.site_settings
    FOR SELECT USING (TRUE);
CREATE POLICY "CMS manage site_settings" ON public.site_settings
    FOR ALL USING (public.has_permission('manage_settings') OR public.has_permission('manage_theme'))
    WITH CHECK (public.has_permission('manage_settings') OR public.has_permission('manage_theme'));

CREATE POLICY "Website reads site_content" ON public.site_content
    FOR SELECT USING (TRUE);
CREATE POLICY "CMS manage site_content" ON public.site_content
    FOR ALL USING (public.has_permission('manage_settings') OR public.has_permission('manage_homepage'))
    WITH CHECK (public.has_permission('manage_settings') OR public.has_permission('manage_homepage'));

-- ----------------------------------------------------------------------------
-- Menus, Menu Items, Pages
-- ----------------------------------------------------------------------------
CREATE POLICY "Website reads active menus" ON public.menus
    FOR SELECT USING (is_active = TRUE OR public.has_permission('manage_settings'));
CREATE POLICY "CMS manage menus" ON public.menus
    FOR ALL USING (public.has_permission('manage_settings'))
    WITH CHECK (public.has_permission('manage_settings'));

CREATE POLICY "Website reads active menu_items" ON public.menu_items
    FOR SELECT USING (is_active = TRUE OR public.has_permission('manage_settings'));
CREATE POLICY "CMS manage menu_items" ON public.menu_items
    FOR ALL USING (public.has_permission('manage_settings'))
    WITH CHECK (public.has_permission('manage_settings'));

CREATE POLICY "Website reads published pages" ON public.pages
    FOR SELECT USING (status = 'published' OR public.has_permission('manage_pages'));
CREATE POLICY "CMS manage pages" ON public.pages
    FOR ALL USING (public.has_permission('manage_pages'))
    WITH CHECK (public.has_permission('manage_pages'));

-- ----------------------------------------------------------------------------
-- Advertisements, Announcements, Comments, SEO
-- ----------------------------------------------------------------------------
CREATE POLICY "Website reads active ads" ON public.advertisements
    FOR SELECT USING (
        (is_active = TRUE
         AND (start_date IS NULL OR start_date <= NOW())
         AND (end_date IS NULL OR end_date >= NOW()))
        OR public.has_permission('manage_ads')
    );
CREATE POLICY "CMS manage ads" ON public.advertisements
    FOR ALL USING (public.has_permission('manage_ads'))
    WITH CHECK (public.has_permission('manage_ads'));

CREATE POLICY "Website reads active announcements" ON public.announcements
    FOR SELECT USING (
        (is_active = TRUE
         AND (start_date IS NULL OR start_date <= NOW())
         AND (end_date IS NULL OR end_date >= NOW()))
        OR public.has_permission('manage_settings')
    );
CREATE POLICY "CMS manage announcements" ON public.announcements
    FOR ALL USING (public.has_permission('manage_settings'))
    WITH CHECK (public.has_permission('manage_settings'));

CREATE POLICY "Website reads approved comments" ON public.comments
    FOR SELECT USING (status = 'approved' OR public.has_permission('manage_comments'));
CREATE POLICY "Readers insert pending comments" ON public.comments
    FOR INSERT WITH CHECK (auth.uid() IS NOT NULL AND status = 'pending');
CREATE POLICY "CMS moderate comments" ON public.comments
    FOR UPDATE USING (public.has_permission('manage_comments'))
    WITH CHECK (public.has_permission('manage_comments'));
CREATE POLICY "CMS delete comments" ON public.comments
    FOR DELETE USING (public.has_permission('manage_comments'));

CREATE POLICY "Website reads seo_settings" ON public.seo_settings
    FOR SELECT USING (TRUE);
CREATE POLICY "CMS manage seo_settings" ON public.seo_settings
    FOR ALL USING (public.has_permission('manage_seo'))
    WITH CHECK (public.has_permission('manage_seo'));

-- ----------------------------------------------------------------------------
-- Activity Logs & Revisions (Staff Only)
-- ----------------------------------------------------------------------------
CREATE POLICY "Staff view activity logs" ON public.activity_logs
    FOR SELECT USING (public.has_permission('view_logs'));
CREATE POLICY "Staff append activity logs" ON public.activity_logs
    FOR INSERT WITH CHECK (public.is_cms_staff());

CREATE POLICY "Staff read revisions" ON public.revisions
    FOR SELECT USING (public.is_cms_staff());
CREATE POLICY "Staff create revisions" ON public.revisions
    FOR INSERT WITH CHECK (public.is_cms_staff());
