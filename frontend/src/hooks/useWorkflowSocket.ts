import { useEffect, useRef, useState, useCallback } from 'react';
import { Client } from '@stomp/stompjs';
import type { WorkflowStatus } from '../types';

export function useWorkflowSocket() {
  const clientRef = useRef<Client | null>(null);
  const [connected, setConnected] = useState(false);
  const [events, setEvents] = useState<WorkflowStatus[]>([]);

  const clearEvents = useCallback(() => setEvents([]), []);

  useEffect(() => {
    let client: Client;
    try {
      client = new Client({
        brokerURL: `ws://${window.location.host}/ws/workflow/websocket`,
        reconnectDelay: 5000,
        onConnect: () => {
          setConnected(true);
          client.subscribe('/topic/workflow', (message) => {
            const status: WorkflowStatus = JSON.parse(message.body);
            setEvents((prev) => [...prev, status]);
          });
        },
        onDisconnect: () => setConnected(false),
        onStompError: (frame) => {
          console.error('STOMP error:', frame.headers['message']);
        },
        onWebSocketError: (event) => {
          console.error('WebSocket error:', event);
        },
      });

      client.activate();
      clientRef.current = client;
    } catch (err) {
      console.error('Failed to initialize WebSocket:', err);
    }

    return () => {
      if (client) {
        client.deactivate();
      }
    };
  }, []);

  return { connected, events, clearEvents };
}
