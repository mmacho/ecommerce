import { Service, signal } from '@angular/core';

export type FeedbackTone = 'info' | 'error';

@Service()
export class FeedbackService {
  private timer?: ReturnType<typeof setTimeout>;
  readonly message = signal('');
  readonly tone = signal<FeedbackTone>('info');

  show(message: string, tone: FeedbackTone = 'info', durationMs = 3000): void {
    clearTimeout(this.timer);
    this.message.set(message);
    this.tone.set(tone);
    this.timer = setTimeout(() => this.message.set(''), durationMs);
  }

  clear(): void {
    clearTimeout(this.timer);
    this.message.set('');
  }
}
