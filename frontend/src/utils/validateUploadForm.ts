// The same rules as the backend (VideoUploadService), so the user sees the errors before sending the file
export const TITLE_REQUIRED = 'Enter a title';
export const TITLE_TOO_LONG = 'The title is too long (max 255 characters)';
export const DESCRIPTION_REQUIRED = 'Enter a description';
export const DESCRIPTION_TOO_LONG = 'The description is too long (max 5000 characters)';
export const FILE_REQUIRED = 'Choose a video file';
export const FILE_NOT_MP4 = 'The file must be an MP4 video';
export const FILE_TOO_BIG = 'The file is too big (max 100 MB)';

const MAX_TITLE_LENGTH = 255;
const MAX_DESCRIPTION_LENGTH = 5000;
const MAX_FILE_SIZE = 100 * 1024 * 1024;

// One error message per wrong field. A field without error is not in the object.
export interface UploadFormErrors {
  title?: string;
  description?: string;
  file?: string;
}

export function validateUploadForm(title: string, description: string, file: File | null): UploadFormErrors {
  const errors: UploadFormErrors = {};

  if (title.trim() === '') {
    errors.title = TITLE_REQUIRED;
  } else if (title.length > MAX_TITLE_LENGTH) {
    errors.title = TITLE_TOO_LONG;
  }

  if (description.trim() === '') {
    errors.description = DESCRIPTION_REQUIRED;
  } else if (description.length > MAX_DESCRIPTION_LENGTH) {
    errors.description = DESCRIPTION_TOO_LONG;
  }

  if (file === null) {
    errors.file = FILE_REQUIRED;
  } else if (file.type !== 'video/mp4') {
    errors.file = FILE_NOT_MP4;
  } else if (file.size > MAX_FILE_SIZE) {
    errors.file = FILE_TOO_BIG;
  }

  return errors;
}
