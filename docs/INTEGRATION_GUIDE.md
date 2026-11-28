# NovelCMS — Supabase & Existing Website Integration Guide

> ⚠️ **PERINGATAN — BACA DULU**
>
> Migrasi di `supabase/migrations/` (001–004) adalah **scaffold generik dari
> Google AI Studio dan TIDAK BOLEH dijalankan** ke proyek Nara Novel.
> Skema database Nara Novel sudah ada dan berbeda total (tidak ada Supabase
> Auth, tidak ada tabel `profiles`/`roles`/`permissions`/`site_settings`/
> `site_content`/`homepage_sections`/`media`/`pages`/`menus`/
> `advertisements`/`announcements`/`revisions`/`activity_logs`/`genres`/
> `categories`, dan tidak ada fungsi `has_permission()`).
>
> Aplikasi ini terhubung ke **proyek Supabase Nara Novel yang sudah ada**
> (https://omjfsrkzhmmfwxhrpvww.supabase.co) dan memakai tabel aslinya:
> `authors`, `novels`, `chapters`, `site_banners`, `site_events`, dan
> bucket Storage `covers`.
>
> Login memakai **akun pemilik (Fikri)** — Nama + Kata Sandi dari tabel
> `authors` — **bukan Supabase Auth**.

## Architecture
```
NovelCMS (Admin Control Panel)
        │  CRUD / Auth / Storage / Realtime
        ▼
    Supabase (PostgreSQL + RLS + Auth + Storage + Realtime)
        │  Read-only public queries + Realtime subscriptions
        ▼
Existing Web Novel Website (Next.js / React / Vue / SSR)
```

---

## A. Supabase Project Setup
1. Create a new project at [supabase.com](https://supabase.com).
2. Navigate to **Project Settings → API** and copy:
   - `Project URL` (`SUPABASE_URL`)
   - `anon` `public` key (`SUPABASE_ANON_KEY`)
3. **NEVER** put `service_role` key into the CMS app or frontend website.

## B. Database Migrations
Open **Supabase Dashboard → SQL Editor** and execute the files in order:
1. `supabase/migrations/001_schema.sql`
2. `supabase/migrations/002_rls_policies.sql`
3. `supabase/migrations/003_storage.sql`
4. `supabase/migrations/004_seed_rbac.sql`

## C. Row Level Security (RLS)
- RLS is enabled on **every** table (`novels`, `chapters`, `banners`, `site_settings`, `site_content`, `homepage_sections`, `media`, `pages`, `menus`, `menu_items`, `advertisements`, `announcements`, `comments`, `activity_logs`, `revisions`, `profiles`, `roles`, `role_permissions`).
- Anonymous website visitors can **only** `SELECT` published novels/chapters, active banners/ads/announcements within their start/end dates, active menus, published pages, approved comments, and `site_settings` / `site_content` / `seo_settings`.
- All CMS writes verify `public.has_permission(...)` directly inside PostgreSQL RLS.

## D. Storage Buckets & Policies
Six buckets are created automatically by `003_storage.sql`:
- `site-assets`, `novel-covers`, `chapter-images`, `avatars`, `banners`, `advertisements`
- Public `SELECT` is enabled so your existing website can serve images directly via CDN URLs; uploads/updates/deletes require `manage_media` permission.

## E. Environment Variables
Configure in **AI Studio → Secrets** (or `.env` locally, never commit `.env`):
```properties
SUPABASE_URL=https://your-project-id.supabase.co
SUPABASE_ANON_KEY=your-supabase-anon-key
```

## F. Running the Android CMS App
1. Set `SUPABASE_URL` and `SUPABASE_ANON_KEY` in AI Studio Secrets.
2. Launch the app in the Android preview/emulator and sign in with your admin email & password.

## G. Integrating Your Existing Web Novel Website
Your existing website reads directly from Supabase using `@supabase/supabase-js` with the `anon` key:

```ts
import { createClient } from '@supabase/supabase-js'

export const supabase = createClient(
  process.env.NEXT_PUBLIC_SUPABASE_URL!,
  process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY!
)

// 1. Global Site Settings, Theme & Maintenance Check
export async function getSiteSettings() {
  const { data } = await supabase
    .from('site_settings')
    .select('*')
    .eq('singleton_key', 'global')
    .single()
  return data
}

// 2. Site Content Key-Value Map
export async function getSiteContentMap() {
  const { data } = await supabase.from('site_content').select('content_key, content_value')
  return Object.fromEntries((data ?? []).map((row) => [row.content_key, row.content_value]))
}

// 3. Homepage Sections ordered by display_order
export async function getHomepageSections() {
  const { data } = await supabase
    .from('homepage_sections')
    .select('*')
    .eq('is_active', true)
    .order('display_order', { ascending: true })
  return data ?? []
}

// 4. Active Banners (RLS automatically enforces schedule window)
export async function getActiveBanners(position?: string) {
  let query = supabase
    .from('banners')
    .select('*')
    .eq('is_active', true)
    .order('display_order', { ascending: true })
  if (position) query = query.eq('position', position)
  const { data } = await query
  return data ?? []
}

// 5. Navigation Menus (Header / Footer)
export async function getMenu(location: 'header' | 'footer') {
  const { data } = await supabase
    .from('menus')
    .select('*, menu_items(*)')
    .eq('location', location)
    .eq('is_active', true)
    .single()
  return data
}

// 6. Published Novels & Chapters
export async function getPublishedNovels(filter?: { featured?: boolean; popular?: boolean }) {
  let query = supabase
    .from('novels')
    .select('*, authors(name, slug, avatar_url), genres(name, slug)')
    .order('updated_at', { ascending: false })
  if (filter?.featured) query = query.eq('is_featured', true)
  if (filter?.popular) query = query.eq('is_popular', true)
  const { data } = await query
  return data ?? []
}

// 7. Realtime Live Updates (e.g. Banners, Maintenance Mode, Announcements)
export function subscribeToSiteUpdates(onChange: () => void) {
  return supabase
    .channel('cms-live-sync')
    .on('postgres_changes', { event: '*', schema: 'public', table: 'site_settings' }, onChange)
    .on('postgres_changes', { event: '*', schema: 'public', table: 'banners' }, onChange)
    .on('postgres_changes', { event: '*', schema: 'public', table: 'announcements' }, onChange)
    .on('postgres_changes', { event: '*', schema: 'public', table: 'homepage_sections' }, onChange)
    .subscribe()
}
```

### Cache Invalidation (`config_version` & Next.js ISR)
Whenever an admin publishes changes or bumps config version in NovelCMS, `site_settings.config_version` increments. Your existing website can:
1. Subscribe via Supabase Realtime (`site_settings` updates) to trigger client re-fetch, or
2. Check `site_settings.config_version` / `updated_at` in SSR middleware or Next.js `revalidateTag('cms-config')` webhook.

## H. Creating Your First Admin Account
1. In **Supabase Dashboard → Authentication → Users**, click **Add user** (email + password).
2. Run in SQL Editor:
```sql
UPDATE public.profiles
SET role_slug = 'super_admin', is_active = TRUE
WHERE email = 'admin@yourdomain.com';
```
3. Sign in through the **NovelCMS** Android app using those credentials.

## I. Deployment & J. Security Checklist
- Keep `SUPABASE_SERVICE_ROLE_KEY` exclusively in server-side functions if ever needed; never ship it in client apps.
- Audit `activity_logs` regularly for sensitive configuration changes.
- Review `custom_css`, `custom_header_code`, and `custom_footer_code` before enabling on production websites to avoid injecting untrusted scripts.
- Verify Supabase Auth **Email Confirmations** and **Site URL / Redirect URLs** under Authentication → URL Configuration.
