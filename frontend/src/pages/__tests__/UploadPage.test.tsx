import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import axios from 'axios';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import UploadPage from '../UploadPage';

jest.mock('axios', () => ({
  __esModule: true,
  default: { get: jest.fn(), post: jest.fn() },
}));
const mockedPost = axios.post as jest.Mock;

const catVideo = new File(['abc'], 'cat.mp4', { type: 'video/mp4' });

// The upload page is at /upload; /videos/:id is a fake video page to check the navigation
function renderUploadPage() {
  render(
    <MemoryRouter initialEntries={['/upload']}>
      <Routes>
        <Route path="/upload" element={<UploadPage />} />
        <Route path="/videos/:id" element={<p>Fake video page</p>} />
      </Routes>
    </MemoryRouter>
  );
}

// applyAccept: false lets the tests choose a file that is not an MP4 (to check the error)
async function fillTheForm(file: File | null, title: string, description: string) {
  const user = userEvent.setup({ applyAccept: false });
  if (file !== null) {
    await user.upload(screen.getByLabelText('Video file'), file);
  }
  if (title !== '') {
    await user.type(screen.getByLabelText('Title'), title);
  }
  if (description !== '') {
    await user.type(screen.getByLabelText('Description'), description);
  }
  await user.click(screen.getByRole('button', { name: 'Upload' }));
}

describe('UploadPage', () => {
  beforeEach(() => {
    mockedPost.mockReset();
  });

  it('shows a title, the file, title and description fields and a button', () => {
    renderUploadPage();

    expect(screen.getByRole('heading', { name: 'Upload a video' })).toBeInTheDocument();
    expect(screen.getByLabelText('Video file')).toHaveAttribute('type', 'file');
    expect(screen.getByLabelText('Title')).toBeInTheDocument();
    expect(screen.getByLabelText('Description').tagName).toBe('TEXTAREA');
    expect(screen.getByRole('button', { name: 'Upload' })).toBeInTheDocument();
  });

  // ----- Errors next to the wrong fields, nothing sent -----

  it('shows an error next to every empty field and does not call the API', async () => {
    renderUploadPage();

    await fillTheForm(null, '', '');

    expect(screen.getByLabelText('Video file')).toHaveAccessibleDescription('Choose a video file');
    expect(screen.getByLabelText('Title')).toHaveAccessibleDescription('Enter a title');
    expect(screen.getByLabelText('Description')).toHaveAccessibleDescription('Enter a description');
    expect(mockedPost).not.toHaveBeenCalled();
  });

  it('shows an error when the file is not an MP4 video and does not call the API', async () => {
    renderUploadPage();
    const textFile = new File(['abc'], 'notes.txt', { type: 'text/plain' });

    await fillTheForm(textFile, 'My cat', 'My cat playing');

    expect(screen.getByLabelText('Video file')).toHaveAccessibleDescription('The file must be an MP4 video');
    expect(mockedPost).not.toHaveBeenCalled();
  });

  // ----- Good data: the video is sent and I go to its page -----

  it('sends the file, the title and the description with my session', async () => {
    mockedPost.mockResolvedValue({ data: { id: 7 } });
    renderUploadPage();

    await fillTheForm(catVideo, 'My cat', 'My cat playing');

    // In the tests API_BASE_URL is "other" (see jest.setup.ts)
    expect(mockedPost).toHaveBeenCalledWith('other/videos', expect.any(FormData), { withCredentials: true });
    const sentData = mockedPost.mock.calls[0][1] as FormData;
    expect(sentData.get('file')).toBe(catVideo);
    expect(sentData.get('title')).toBe('My cat');
    expect(sentData.get('description')).toBe('My cat playing');
  });

  it('goes to the page of the new video after the upload', async () => {
    mockedPost.mockResolvedValue({ data: { id: 7 } });
    renderUploadPage();

    await fillTheForm(catVideo, 'My cat', 'My cat playing');

    expect(await screen.findByText('Fake video page')).toBeInTheDocument();
  });

  it('shows a message and disables the button while uploading', async () => {
    mockedPost.mockReturnValue(new Promise(() => {}));
    renderUploadPage();

    await fillTheForm(catVideo, 'My cat', 'My cat playing');

    expect(screen.getByText('Uploading...')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Upload' })).toBeDisabled();
  });

  // ----- The upload fails -----

  it('shows an error and stays on the page when the upload fails', async () => {
    mockedPost.mockRejectedValue({ response: { status: 400 } });
    renderUploadPage();

    await fillTheForm(catVideo, 'My cat', 'My cat playing');

    expect(await screen.findByText('Could not upload the video. Try again.')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Upload a video' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Upload' })).toBeEnabled();
  });
});
