import java.nio.ByteBuffer;

public class SessionState {
    enum State {READING_KEY, READING_TYPE, READING_SIZE, READING_DATA, SENDING_ACK}

    State currentState = State.READING_KEY;
    ByteBuffer buffer = ByteBuffer.allocate(8); //key
    long xorSeed;
    byte testType;
    int expectedDataSize;
    int totalMessagesRead = 0;

    long nextKey() {
        xorSeed ^= xorSeed << 13;
        xorSeed ^= xorSeed >>> 7;
        xorSeed ^= xorSeed << 17;
        return xorSeed;
    }

}
