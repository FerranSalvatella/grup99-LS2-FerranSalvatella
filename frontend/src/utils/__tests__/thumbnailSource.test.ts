import { DEFAULT_THUMBNAIL, thumbnailSource } from '../thumbnailSource';

describe('thumbnailSource', () => {
  it('gives the media URL of the thumbnail', () => {
    // In the tests MEDIA_BASE_URL is "development" (see jest.setup.ts)
    expect(thumbnailSource('/media/3.webp')).toBe('development/3.webp');
  });

  it('gives the default image when the video has no thumbnail', () => {
    expect(thumbnailSource(null)).toBe(DEFAULT_THUMBNAIL);
  });
});
