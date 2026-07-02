declare module "@stomp/stompjs" {
  export type IMessage = {
    body: string;
  };

  export class Client {
    constructor(config: {
      webSocketFactory?: () => WebSocket;
      reconnectDelay?: number;
      heartbeatIncoming?: number;
      heartbeatOutgoing?: number;
      onConnect?: () => void;
      onDisconnect?: () => void;
      onStompError?: () => void;
      onWebSocketClose?: () => void;
    });

    activate(): void;
    deactivate(): Promise<void> | void;
    subscribe(destination: string, callback: (message: IMessage) => void): void;
  }
}
