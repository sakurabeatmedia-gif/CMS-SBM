-- ============================================================================
-- NovelCMS: Supabase Storage Buckets & Security Policies
-- ============================================================================

INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES
    ('site-assets', 'site-assets', TRUE, 10485760, ARRAY['image/png', 'image/jpeg', 'image/webp', 'image/svg+xml', 'image/x-icon']),
    ('novel-covers', 'novel-covers', TRUE, 10485760, ARRAY['image/png', 'image/jpeg', 'image/webp']),
    ('chapter-images', 'chapter-images', TRUE, 10485760, ARRAY['image/png', 'image/jpeg', 'image/webp']),
    ('avatars', 'avatars', TRUE, 5242880, ARRAY['image/png', 'image/jpeg', 'image/webp']),
    ('banners', 'banners', TRUE, 10485760, ARRAY['image/png', 'image/jpeg', 'image/webp']),
    ('advertisements', 'advertisements', TRUE, 10485760, ARRAY['image/png', 'image/jpeg', 'image/webp', 'image/gif'])
ON CONFLICT (id) DO NOTHING;

-- Public read access so the existing website can render covers, banners, logos
CREATE POLICY "Public read CMS media buckets"
ON storage.objects FOR SELECT
USING (bucket_id IN ('site-assets', 'novel-covers', 'chapter-images', 'avatars', 'banners', 'advertisements'));

-- Only authenticated CMS staff with manage_media (or upload permission) can upload/replace/delete
CREATE POLICY "CMS staff upload media"
ON storage.objects FOR INSERT
TO authenticated
WITH CHECK (
    bucket_id IN ('site-assets', 'novel-covers', 'chapter-images', 'avatars', 'banners', 'advertisements')
    AND public.has_permission('manage_media')
);

CREATE POLICY "CMS staff update media"
ON storage.objects FOR UPDATE
TO authenticated
USING (
    bucket_id IN ('site-assets', 'novel-covers', 'chapter-images', 'avatars', 'banners', 'advertisements')
    AND public.has_permission('manage_media')
);

CREATE POLICY "CMS staff delete media"
ON storage.objects FOR DELETE
TO authenticated
USING (
    bucket_id IN ('site-assets', 'novel-covers', 'chapter-images', 'avatars', 'banners', 'advertisements')
    AND public.has_permission('manage_media')
);
