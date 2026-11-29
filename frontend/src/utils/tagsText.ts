// The edit form shows the tags as one text separated by commas: "cat, funny"

// From the list of tags to the text of the form
export function tagsToText(tags: string[]): string {
  return tags.join(', ');
}

// From the text of the form to the list of tags: no spaces around each tag and no empty tags
export function textToTags(text: string): string[] {
  const tags: string[] = [];
  for (const part of text.split(',')) {
    const tag = part.trim();
    if (tag !== '') {
      tags.push(tag);
    }
  }
  return tags;
}
