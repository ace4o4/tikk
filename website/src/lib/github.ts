export interface ReleaseInfo {
  tagName: string;
  version: string;
  apkUrl: string;
  sizeLabel: string;
  sha256: string | null;
  notes: string;
  publishedAt: string;
  downloadCount: number;
}

export interface ReleaseStats {
  totalDownloads: number;
  releaseCount: number;
}

export const FALLBACK_APK_URL = 'https://github.com/ace4o4/tikk/releases/download/v1.1.5/Tikk-1.1.5.apk';
const CACHE_KEY = 'tikk_latest_release_v3';
const CACHE_TTL_MS = 10 * 60 * 1000;

export function extractSha256(body: string): string | null {
  const m = body.match(/sha-?256\s*[:=]\s*([0-9a-f]{64})/i);
  return m ? m[1].toLowerCase() : null;
}

function mapRelease(json: Record<string, unknown>): ReleaseInfo {
  const assets = Array.isArray(json.assets) ? json.assets : [];
  const apkAssets = assets.filter(
    (a: { name?: string }) => typeof a?.name === 'string' && a.name.toLowerCase().endsWith('.apk')
  );
  const primary =
    apkAssets.find((a: { name?: string }) => /^Tikk-\d/i.test(a.name || '')) || apkAssets[0];
  const dlSum = apkAssets.reduce(
    (sum: number, a: { download_count?: number }) => sum + (Number(a.download_count) || 0),
    0
  );
  const tag = String(json.tag_name || 'v1.1.5');
  const sizeMb = primary?.size ? `${(Number(primary.size) / (1024 * 1024)).toFixed(1)} MB` : '8 MB';
  return {
    tagName: tag,
    version: tag.replace(/^v/i, ''),
    apkUrl: String(primary?.browser_download_url || FALLBACK_APK_URL),
    sizeLabel: sizeMb,
    sha256: extractSha256(String(json.body || '')),
    notes: String(json.body || ''),
    publishedAt: String(json.published_at || '').slice(0, 10),
    downloadCount: dlSum
  };
}

export async function fetchLatestRelease(): Promise<ReleaseInfo | null> {
  try {
    const raw = sessionStorage.getItem(CACHE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as { at: number; data: ReleaseInfo };
      if (Date.now() - parsed.at < CACHE_TTL_MS) return parsed.data;
    }
  } catch {
    // ignore
  }

  try {
    const res = await fetch('https://api.github.com/repos/ace4o4/tikk/releases/latest', {
      headers: { Accept: 'application/vnd.github+json' }
    });
    if (!res.ok) return null;
    const info = mapRelease(await res.json());
    try {
      sessionStorage.setItem(CACHE_KEY, JSON.stringify({ at: Date.now(), data: info }));
    } catch {
      // ignore
    }
    return info;
  } catch {
    return null;
  }
}

export async function fetchAllReleases(limit = 10): Promise<ReleaseInfo[]> {
  try {
    const res = await fetch(`https://api.github.com/repos/ace4o4/tikk/releases?per_page=${limit}`, {
      headers: { Accept: 'application/vnd.github+json' }
    });
    if (!res.ok) return [];
    const arr = await res.json();
    if (!Array.isArray(arr)) return [];
    return arr.map((item) => mapRelease(item));
  } catch {
    return [];
  }
}
