import { fireEvent, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import FileField from '../FileField';

describe('FileField', () => {
  it('shows a file input with its label and the accepted type', () => {
    render(<FileField label="Video file" accept="video/mp4" onChange={() => {}} />);

    expect(screen.getByLabelText('Video file')).toHaveAttribute('type', 'file');
    expect(screen.getByLabelText('Video file')).toHaveAttribute('accept', 'video/mp4');
  });

  it('sends the chosen file to onChange', async () => {
    const onChange = jest.fn();
    const video = new File(['abc'], 'cat.mp4', { type: 'video/mp4' });
    render(<FileField label="Video file" accept="video/mp4" onChange={onChange} />);

    await userEvent.upload(screen.getByLabelText('Video file'), video);

    expect(onChange).toHaveBeenCalledWith(video);
  });

  it('sends null when the choice is cancelled (no file)', () => {
    const onChange = jest.fn();
    render(<FileField label="Video file" accept="video/mp4" onChange={onChange} />);

    fireEvent.change(screen.getByLabelText('Video file'), { target: { files: [] } });

    expect(onChange).toHaveBeenCalledWith(null);
  });

  it('shows the error next to its input', () => {
    render(<FileField label="Video file" accept="video/mp4" onChange={() => {}} error="Choose a video file" />);

    expect(screen.getByLabelText('Video file')).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByLabelText('Video file')).toHaveAccessibleDescription('Choose a video file');
  });
});
