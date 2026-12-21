import { SystemMessage } from '../types/systemMessage';

const STORAGE_KEY_READ_STATES = 'wachy_system_message_read_states';

export const INITIAL_SYSTEM_MESSAGES: SystemMessage[] = [
  {
    id: 'sys_msg_001',
    title: 'Welcome to Wachy System Center',
    body: 'Wachy official communications and maintenance announcements will be published here directly from the Wachy administration team.',
    sender: 'Wachy Team',
    timestampMs: Date.now() - 3600 * 1000 * 2,
    category: 'Information',
    priority: 'normal',
    isRead: false
  },
  {
    id: 'sys_msg_002',
    title: 'Scheduled Server Maintenance Notice',
    body: 'Wachy watch party infrastructure will undergo routine performance optimization and database maintenance. Brief connection hiccups may occur.',
    sender: 'Wachy Team',
    timestampMs: Date.now() - 3600 * 1000 * 24,
    category: 'Maintenance',
    priority: 'high',
    isRead: false
  },
  {
    id: 'sys_msg_003',
    title: 'Wachy v1.0 Android Release & Performance Update',
    body: 'We have upgraded our synchronization engine, optimized memory footprint for long watch party sessions, and introduced native Per-App Language preferences.',
    sender: 'Wachy Team',
    timestampMs: Date.now() - 3600 * 1000 * 48,
    category: 'Update Announcement',
    priority: 'normal',
    isRead: true
  },
  {
    id: 'sys_msg_004',
    title: 'Important Security & Connection Guidelines',
    body: 'Never share your recovery credentials or private room keys with unverified users. Report suspicious activity through the recent people or support channels.',
    sender: 'Wachy Team',
    timestampMs: Date.now() - 3600 * 1000 * 72,
    category: 'Important',
    priority: 'high',
    isRead: false
  }
];

export function getStoredReadStates(): Record<string, boolean> {
  try {
    const raw = localStorage.getItem(STORAGE_KEY_READ_STATES);
    if (raw) return JSON.parse(raw);
  } catch {}
  return {};
}

export function saveStoredReadState(messageId: string, isRead: boolean) {
  try {
    const states = getStoredReadStates();
    states[messageId] = isRead;
    localStorage.setItem(STORAGE_KEY_READ_STATES, JSON.stringify(states));
  } catch {}
}

export function saveAllReadStates(messages: SystemMessage[]) {
  try {
    const states = getStoredReadStates();
    messages.forEach((m) => { states[m.id] = true; });
    localStorage.setItem(STORAGE_KEY_READ_STATES, JSON.stringify(states));
  } catch {}
}
