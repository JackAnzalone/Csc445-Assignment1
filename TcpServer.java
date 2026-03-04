import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class TcpServer {
    int PORT;

    TcpServer(int portNum) {
        this.PORT = portNum;
    }

    public void runService() throws Exception {
        try (Selector selector = Selector.open()) {
            ServerSocketChannel serverChannel = ServerSocketChannel.open();
            serverChannel.bind(new InetSocketAddress(PORT));
            serverChannel.configureBlocking(false);
            serverChannel.register(selector, SelectionKey.OP_ACCEPT);

            InetSocketAddress localAddress = (InetSocketAddress) serverChannel.getLocalAddress();
            System.out.println("Starting TCP server on port " + PORT);
            System.out.println("--- Server Info ---");
            System.out.println("Host: " + localAddress.getHostName());
            System.out.println("IP:   " + localAddress.getAddress().getHostAddress());
            System.out.println("Port: " + localAddress.getPort());
            System.out.println("--------------------");

            while(true) {
                selector.select();
                Iterator<SelectionKey> keyIterator = selector.selectedKeys().iterator();
                while(keyIterator.hasNext()) {
                    SelectionKey key = keyIterator.next();
                    keyIterator.remove();

                    if(key.isAcceptable()) {
                        SocketChannel client = serverChannel.accept();
                        client.configureBlocking(false);
                        //test
                        System.out.println("Connection Accepted From: "+client.getRemoteAddress());
                        client.register(selector, SelectionKey.OP_READ, new SessionState());
                    } else if(key.isReadable()) {
                        handleRead(key);
                    }

                }

            }
        } catch (Exception e) {
            System.err.println("Error: "+ e.getMessage());
        }
    }


    private void handleRead(SelectionKey key) throws IOException {
        SocketChannel client = (SocketChannel) key.channel();
        SessionState state = (SessionState) key.attachment();

        if(client.read(state.buffer) == -1) {
            client.close();
            return;
        }
        //if key buffer isn't full, wait
        if(state.buffer.hasRemaining()) return;

        state.buffer.flip();
        switch(state.currentState) {
            case READING_KEY:
                state.xorSeed = state.buffer.getLong();
                state.currentState = SessionState.State.READING_TYPE;
                state.buffer = ByteBuffer.allocate(1); //prepare to read test type byte
                break;

            case READING_TYPE:
                state.testType = state.buffer.get();
                state.currentState = SessionState.State.READING_SIZE;
                state.buffer = ByteBuffer.allocate(4);
                break;

            case READING_SIZE:
                state.expectedDataSize = state.buffer.getInt();
                state.buffer = ByteBuffer.allocate(state.expectedDataSize);
                state.currentState = SessionState.State.READING_DATA;
                break;

            case READING_DATA:
                if(state.testType == 0x01) {
                    boolean isValid = true;
                    for(int i = 0; i < state.expectedDataSize; i++) {
                        byte receivedByte = state.buffer.get(i);
                        state.xorSeed = xorShift(state.xorSeed); //match client seed update

                        byte decrypted = (byte) (receivedByte ^ (byte)state.xorSeed);
                        if(decrypted != (byte) 'J') {
                            isValid = false;
                        }
                    }
                    if(!isValid) {
                        System.err.println("Failed to validate message!");
                    }
                    //echo back
                    state.buffer.rewind();
                    while(state.buffer.hasRemaining()) {
                        client.write(state.buffer);
                    }
                    //reset
                    state.currentState = SessionState.State.READING_TYPE;
                    state.buffer = ByteBuffer.allocate(1);
                    break;
                } else if(state.testType == 0x02) {
                    //decrypt
                    boolean isValid = true;
                    for(int i = 0; i < state.expectedDataSize; i++) {
                        byte receivedByte = state.buffer.get();
                        state.xorSeed = xorShift(state.xorSeed);
                        byte decrypted = (byte) (receivedByte ^ (byte)state.xorSeed);
                        if(decrypted != 'J') {
                            isValid = false;
                            break;
                        }
                    }

                    if(!isValid) {
                        System.err.println("TPUT Validation failed");
                    }

                    ByteBuffer ack = ByteBuffer.allocate(8);
                    ack.putLong(state.xorSeed);
                    ack.flip();
                    while(ack.hasRemaining()) client.write(ack);
                    //reset
                    state.currentState = SessionState.State.READING_TYPE;
                    state.buffer = ByteBuffer.allocate(1);
                    break;
                }
        }
    }

    private long xorShift(long r) {
        r ^= r << 13;
        r ^= r >>> 7;
        r ^= r << 17;
        return r;
    }
}



