import { buildMediaUrl } from './buildMediaUrl';

// Image shown for videos without thumbnail (frontend/public/default-thumbnail.svg)
export const DEFAULT_THUMBNAIL = '/default-thumbnail.svg';

// The URL of the thumbnail to show: the real one, or the default image if the video has none
export function thumbnailSource(thumbnailUrl: string | null): string {
  if (thumbnailUrl === null) {
    return DEFAULT_THUMBNAIL;
  }
  return buildMediaUrl(thumbnailUrl);
}
