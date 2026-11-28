import axios from 'axios';
import { FormEvent, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import FileField from '../components/FileField';
import FormField from '../components/FormField';
import { getEnv } from '../utils/Env';
import { UploadFormErrors, validateUploadForm } from '../utils/validateUploadForm';

// The backend answers the upload with the new video. Here we only need its id.
interface UploadedVideo {
  id: number;
}

// PG-34: form to upload an MP4 video. After the upload it opens the page of the new video.
function UploadPage() {
  const navigate = useNavigate();

  const [file, setFile] = useState<File | null>(null);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [errors, setErrors] = useState<UploadFormErrors>({});
  const [isUploading, setIsUploading] = useState(false);
  const [uploadFailed, setUploadFailed] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    const formErrors = validateUploadForm(title, description, file);
    setErrors(formErrors);
    const formHasErrors =
      formErrors.title !== undefined || formErrors.description !== undefined || formErrors.file !== undefined;
    if (formHasErrors || file === null) {
      return;
    }

    // The names of the parts must be the same as the parameters of the backend
    const formData = new FormData();
    formData.append('file', file);
    formData.append('title', title);
    formData.append('description', description);

    setUploadFailed(false);
    setIsUploading(true);
    try {
      const response = await axios.post<UploadedVideo>(getEnv().API_BASE_URL + '/videos', formData, {
        withCredentials: true,
      });
      navigate('/videos/' + response.data.id);
    } catch {
      setUploadFailed(true);
      setIsUploading(false);
    }
  }

  // noValidate: the browser does not block the form, so our own error messages are shown
  return (
    <main className="container py-4">
      <h1>Upload a video</h1>
      <form onSubmit={handleSubmit} noValidate>
        <FileField label="Video file" accept="video/mp4" onChange={setFile} error={errors.file} />
        <FormField label="Title" type="text" value={title} onChange={setTitle} error={errors.title} />
        <FormField
          label="Description"
          type="textarea"
          value={description}
          onChange={setDescription}
          error={errors.description}
        />
        {isUploading && <p>Uploading...</p>}
        {uploadFailed && <p className="text-danger">Could not upload the video. Try again.</p>}
        <button type="submit" className="btn btn-primary" disabled={isUploading}>
          Upload
        </button>
      </form>
    </main>
  );
}

export default UploadPage;
