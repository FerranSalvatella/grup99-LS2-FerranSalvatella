import { formatLikes } from '../formatLikes';

describe('formatLikes', () => {
  it('uses the singular for one like', () => {
    expect(formatLikes(1)).toBe('1 like');
  });

  it('uses the plural for zero likes', () => {
    expect(formatLikes(0)).toBe('0 likes');
  });

  it('uses the plural for more than one like', () => {
    expect(formatLikes(3)).toBe('3 likes');
  });
});
