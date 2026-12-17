import { act, render, screen } from '@testing-library/react';
import Reveal from '../Reveal';

// A fake IntersectionObserver: the test decides when the element "enters the screen"
let enterTheScreen: () => void = () => {};
const disconnect = jest.fn();

class FakeIntersectionObserver {
  constructor(callback: (entries: { isIntersecting: boolean }[]) => void) {
    enterTheScreen = () => callback([{ isIntersecting: true }]);
  }
  observe() {}
  disconnect() {
    disconnect();
  }
}

describe('Reveal', () => {
  afterEach(() => {
    delete (window as { IntersectionObserver?: unknown }).IntersectionObserver;
    disconnect.mockClear();
  });

  it('shows the content at once when the browser has no IntersectionObserver', () => {
    render(<Reveal>Piano video</Reveal>);

    expect(screen.getByText('Piano video')).toHaveClass('reveal', 'is-visible');
  });

  it('shows the content only when it enters the screen', () => {
    (window as { IntersectionObserver?: unknown }).IntersectionObserver = FakeIntersectionObserver;
    render(<Reveal>Piano video</Reveal>);
    expect(screen.getByText('Piano video')).not.toHaveClass('is-visible');

    act(() => enterTheScreen());

    expect(screen.getByText('Piano video')).toHaveClass('is-visible');
    expect(disconnect).toHaveBeenCalled();
  });

  it('waits a little more for each item of a list, up to a maximum', () => {
    render(
      <>
        <Reveal order={2}>Second</Reveal>
        <Reveal order={50}>Last</Reveal>
      </>
    );

    expect(screen.getByText('Second')).toHaveStyle({ transitionDelay: '0.12s' });
    expect(screen.getByText('Last')).toHaveStyle({ transitionDelay: '0.4s' });
  });
});
