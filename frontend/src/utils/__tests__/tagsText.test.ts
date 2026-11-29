import { tagsToText, textToTags } from '../tagsText';

describe('tagsToText', () => {
  it('joins the tags with a comma and a space', () => {
    expect(tagsToText(['cat', 'funny'])).toBe('cat, funny');
  });

  it('gives an empty text when there are no tags', () => {
    expect(tagsToText([])).toBe('');
  });
});

describe('textToTags', () => {
  it('splits the text by commas', () => {
    expect(textToTags('cat,funny')).toEqual(['cat', 'funny']);
  });

  it('removes the spaces around each tag', () => {
    expect(textToTags('  cat ,  funny  ')).toEqual(['cat', 'funny']);
  });

  it('ignores the empty tags', () => {
    expect(textToTags('cat, , funny,')).toEqual(['cat', 'funny']);
  });

  it('gives no tags for an empty text', () => {
    expect(textToTags('   ')).toEqual([]);
  });
});
