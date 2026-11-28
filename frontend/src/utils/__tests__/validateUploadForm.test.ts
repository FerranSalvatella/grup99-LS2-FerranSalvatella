import {
  DESCRIPTION_REQUIRED,
  DESCRIPTION_TOO_LONG,
  FILE_NOT_MP4,
  FILE_REQUIRED,
  FILE_TOO_BIG,
  TITLE_REQUIRED,
  TITLE_TOO_LONG,
  validateUploadForm,
} from '../validateUploadForm';

const goodFile = new File(['abc'], 'cat.mp4', { type: 'video/mp4' });

describe('validateUploadForm', () => {
  it('gives no errors for good data', () => {
    expect(validateUploadForm('My cat', 'My cat playing', goodFile)).toEqual({});
  });

  it.each(['', '   '])('gives a title error for "%s"', (emptyTitle) => {
    expect(validateUploadForm(emptyTitle, 'My cat playing', goodFile)).toEqual({ title: TITLE_REQUIRED });
  });

  it('gives an error for a title longer than 255 characters', () => {
    expect(validateUploadForm('a'.repeat(256), 'My cat playing', goodFile)).toEqual({ title: TITLE_TOO_LONG });
  });

  it.each(['', '   '])('gives a description error for "%s"', (emptyDescription) => {
    expect(validateUploadForm('My cat', emptyDescription, goodFile)).toEqual({ description: DESCRIPTION_REQUIRED });
  });

  it('gives an error for a description longer than 5000 characters', () => {
    expect(validateUploadForm('My cat', 'a'.repeat(5001), goodFile)).toEqual({ description: DESCRIPTION_TOO_LONG });
  });

  it('gives a file error when there is no file', () => {
    expect(validateUploadForm('My cat', 'My cat playing', null)).toEqual({ file: FILE_REQUIRED });
  });

  it('gives a file error when the file is not an MP4 video', () => {
    const textFile = new File(['abc'], 'notes.txt', { type: 'text/plain' });

    expect(validateUploadForm('My cat', 'My cat playing', textFile)).toEqual({ file: FILE_NOT_MP4 });
  });

  it('gives a file error when the file is bigger than 100 MB', () => {
    const bigFile = new File(['abc'], 'cat.mp4', { type: 'video/mp4' });
    Object.defineProperty(bigFile, 'size', { value: 101 * 1024 * 1024 });

    expect(validateUploadForm('My cat', 'My cat playing', bigFile)).toEqual({ file: FILE_TOO_BIG });
  });

  it('gives all the errors at once', () => {
    expect(validateUploadForm('', '', null)).toEqual({
      title: TITLE_REQUIRED,
      description: DESCRIPTION_REQUIRED,
      file: FILE_REQUIRED,
    });
  });
});
