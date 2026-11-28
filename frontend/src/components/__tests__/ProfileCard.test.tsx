import { render, screen } from '@testing-library/react';
import ProfileCard from '../ProfileCard';

const anna = { username: 'anna', description: 'I like cooking videos', avatarUrl: 'https://example.com/anna.png' };

describe('ProfileCard', () => {
  it('shows the name of the user as a title', () => {
    render(<ProfileCard profile={anna} />);

    expect(screen.getByRole('heading', { name: 'anna' })).toBeInTheDocument();
  });

  it('shows the description', () => {
    render(<ProfileCard profile={anna} />);

    expect(screen.getByText('I like cooking videos')).toBeInTheDocument();
  });

  it('shows the avatar image', () => {
    render(<ProfileCard profile={anna} />);

    expect(screen.getByRole('img', { name: 'Avatar of anna' })).toHaveAttribute('src', 'https://example.com/anna.png');
  });

  it('shows the first letter of the name when there is no avatar', () => {
    render(<ProfileCard profile={{ ...anna, avatarUrl: null }} />);

    expect(screen.getByRole('img', { name: 'Avatar of anna' })).toHaveTextContent('A');
  });

  it('shows the first letter of the name when the avatar is empty', () => {
    render(<ProfileCard profile={{ ...anna, avatarUrl: '' }} />);

    expect(screen.getByRole('img', { name: 'Avatar of anna' })).toHaveTextContent('A');
  });

  it('shows a message when there is no description', () => {
    render(<ProfileCard profile={{ ...anna, description: null }} />);

    expect(screen.getByText('This user has no description yet.')).toBeInTheDocument();
  });
});
