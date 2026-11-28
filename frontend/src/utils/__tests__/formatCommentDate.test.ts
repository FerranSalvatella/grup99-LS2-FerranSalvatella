import { formatCommentDate } from '../formatCommentDate';

describe('formatCommentDate', () => {
  it('shows the day, month, year, hours and minutes', () => {
    expect(formatCommentDate('2026-11-28T20:05:00')).toBe('28/11/2026 20:05');
  });

  it('adds a zero to numbers with one digit', () => {
    expect(formatCommentDate('2026-03-07T09:04:00')).toBe('07/03/2026 09:04');
  });

  it('ignores the seconds and the parts of a second', () => {
    expect(formatCommentDate('2026-11-28T20:05:59.123456')).toBe('28/11/2026 20:05');
  });
});
