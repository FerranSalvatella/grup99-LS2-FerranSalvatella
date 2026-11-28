import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';
import SearchBar from '../SearchBar';

// Shows the current URL, to check where the search bar sends the user
function CurrentUrl() {
  const location = useLocation();
  return <p>Current URL: {location.pathname + location.search}</p>;
}

function renderSearchBar() {
  render(
    <MemoryRouter initialEntries={['/videos/7']}>
      <SearchBar />
      <Routes>
        <Route path="*" element={<CurrentUrl />} />
      </Routes>
    </MemoryRouter>
  );
}

describe('SearchBar', () => {
  it('shows a search box and a search button', () => {
    renderSearchBar();

    expect(screen.getByRole('searchbox', { name: 'Search videos' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Search' })).toBeInTheDocument();
  });

  it('goes to the results page when Enter is pressed', async () => {
    renderSearchBar();

    await userEvent.type(screen.getByRole('searchbox', { name: 'Search videos' }), 'piano{Enter}');

    expect(screen.getByText('Current URL: /search?q=piano')).toBeInTheDocument();
  });

  it('goes to the results page when the button is clicked', async () => {
    renderSearchBar();

    await userEvent.type(screen.getByRole('searchbox', { name: 'Search videos' }), 'piano');
    await userEvent.click(screen.getByRole('button', { name: 'Search' }));

    expect(screen.getByText('Current URL: /search?q=piano')).toBeInTheDocument();
  });

  it('removes the spaces around the text and encodes the spaces inside it', async () => {
    renderSearchBar();

    await userEvent.type(screen.getByRole('searchbox', { name: 'Search videos' }), '  piano music  {Enter}');

    expect(screen.getByText('Current URL: /search?q=piano+music')).toBeInTheDocument();
  });

  it('goes to the home page (all videos) when the search is empty', async () => {
    renderSearchBar();

    await userEvent.type(screen.getByRole('searchbox', { name: 'Search videos' }), '   {Enter}');

    expect(screen.getByText('Current URL: /')).toBeInTheDocument();
  });
});
