import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.util.*;


public class TcpClient {
    String[] host;
    int[] PORTS;
    ArrayList<Double> Rtts = new ArrayList<>();
    ArrayList<Double> Thpts = new ArrayList<>();
    long seed = 12345678L;
    ArrayList<StatsObject> results = new ArrayList<>();

    private static final byte RTT_TEST = 0x01;
    private static final byte TPUT_TEST = 0x02;

    TcpClient(String[] host, int[] port) {
        this.host = host;
        this.PORTS = port;
    }

    public void run() throws Exception {
        for(int i = 0; i < host.length; i++) {
            try (SocketChannel clientChannel = SocketChannel.open(new InetSocketAddress(this.host[i], this.PORTS[i]))) {
                System.out.println("Connected to: "+this.host[i]+" : "+this.PORTS[i]);
                //send starting key
                ByteBuffer seedBuffer = ByteBuffer.allocate(8);
                seedBuffer.putLong(this.seed);
                seedBuffer.flip();
                while(seedBuffer.hasRemaining()) clientChannel.write(seedBuffer);

                initiateRttTest(clientChannel, 8, i, 25);
                initiateRttTest(clientChannel, 8, i, 100);

                initiateRttTest(clientChannel, 64, i, 25);
                initiateRttTest(clientChannel, 64, i, 100);

                initiateRttTest(clientChannel, 256, i, 25);
                initiateRttTest(clientChannel, 256, i, 100);

                initiateRttTest(clientChannel, 512, i, 25);
                initiateRttTest(clientChannel, 512, i, 100);

                initiateThroughputTest(clientChannel, 1024, 1024, i, 25);
                initiateThroughputTest(clientChannel, 1024, 1024, i, 100);

                initiateThroughputTest(clientChannel, 512, 2048, i, 25);
                initiateThroughputTest(clientChannel, 512, 2048, i, 100);

                initiateThroughputTest(clientChannel, 256, 4096, i, 25);
                initiateThroughputTest(clientChannel, 256, 4096, i, 100);

            }
            for(StatsObject s : results) {
                if(s.testType == StatsObject.type.RTT) {
                    System.out.println("RTT results for "+s.host+":"+s.port+" -- Iterations: "+s.iterationCount+" for size "+s.rttSize+" - "+s.RttTime+"ms");
                } else {
                    System.out.println("Throughput results for "+s.host+":"+s.port+" -- Iterations:"+s.iterationCount+" for size "+s.chunkCount
                            +"x"+s.chunkSize+" -> "+s.throughputRate+"Mbps");
                }
            }
        }
    }

    private void initiateRttTest(SocketChannel client, int size, int i, int iteration) {
        for(int j = 0; j < iteration; j++) {
            double rtt = calculateRTT(client, size);
            if(rtt != 0) {
                this.Rtts.add(rtt);
            }
        }
        double average = 0;
        for(double d : Rtts) {
            average += d;
        }
        average = average / Rtts.size();
        StatsObject result = new StatsObject();
        result.setRttInfo(this.host[i], this.PORTS[i], size, average, iteration);
        result.testType = StatsObject.type.RTT;
        this.results.add(result);
        this.Rtts.clear();
    }

    private void initiateThroughputTest(SocketChannel client, int msgSize, int msgNum, int index, int iterations) {
        for(int j = 0; j < iterations; j++) {
            double throughput = calculateThroughput(client, msgSize, msgNum, index);
            if(throughput != 0) {
                this.Thpts.add(throughput);
            }
        }

        double average = 0;
        for(double d : this.Thpts) {
            average += d;
        }
        average = average / this.Thpts.size();

        StatsObject result = new StatsObject();
        result.host = this.host[index];
        result.port = this.PORTS[index];
        result.throughputRate = average;
        result.chunkSize = msgSize;
        result.chunkCount = msgNum;
        result.testType = StatsObject.type.THPT;
        result.iterationCount = iterations;
        this.results.add(result);
    }

    private double calculateRTT(SocketChannel client, int size) {
        try {
            //send test type byte
            ByteBuffer testBuffer = ByteBuffer.allocate(1);
            testBuffer.put(RTT_TEST);
            testBuffer.flip();
            client.write(testBuffer);

            //send data size
            ByteBuffer sizeBuffer = ByteBuffer.allocate(4);
            sizeBuffer.putInt(size);
            sizeBuffer.flip();
            client.write(sizeBuffer);

            byte[] payload = generatePayload(size);
            for(int i = 0; i < payload.length; i++) {
                this.seed = xorShift(this.seed);
                payload[i] ^= (byte)this.seed;
            }
            ByteBuffer buffer = ByteBuffer.wrap(payload);

            //rtt
            long startTime = System.nanoTime();
            while(buffer.hasRemaining()) {
                client.write(buffer);
            }
            ByteBuffer receiveBuffer = ByteBuffer.allocate(size);
            int bytesRead = client.read(receiveBuffer);

            long endTime = System.nanoTime();

            if (bytesRead == -1) {
                System.out.println("Server closed the connection.");
                return 0;
            }
            return (endTime - startTime) / 1_000_000.0;

        } catch (IOException e) {
            System.err.println(e.getMessage());
            return 0;
        }
    }

    private double calculateThroughput(SocketChannel client, int messageSize, int numMessages, int index) {
        try {
            //send test type byte
            ByteBuffer Buffer = ByteBuffer.allocate(1);
            Buffer.put(TPUT_TEST);
            Buffer.flip();
            client.write(Buffer);

            //send data size
            Buffer = ByteBuffer.allocate(4);
            Buffer.putInt(messageSize * numMessages);
            Buffer.flip();
            client.write(Buffer);

            //throughput part
            long startTime = System.nanoTime();
            for(int i = 0; i < numMessages; i++) {
                byte[] data = generatePayload(messageSize);
                for(int j = 0; j < data.length; j++) {
                    this.seed = xorShift(this.seed);
                    data[j] ^= (byte)this.seed;
                }
                ByteBuffer chunk = ByteBuffer.wrap(data);

                while(chunk.hasRemaining()) client.write(chunk);
            }

            //wait for ACK
            ByteBuffer ack = ByteBuffer.allocate(8);
            while(ack.hasRemaining()) {
                if(client.read(ack) == -1) break;
            }
            long endTime = System.nanoTime();

            //stats
            double secondsTaken = (endTime - startTime) / 1_000_000_000.0;
            double megabits = (1024.0 * 1024.0 * 8) / 1_000_000.0;
            double mbps = megabits / secondsTaken;
            return mbps;

        } catch (IOException e) {
            System.err.println(e.getMessage());
            return 0;
        }
    }

    private byte[] generatePayload(int size) {
        byte[] data = new byte[size];
        Arrays.fill(data, (byte) 'J');
        return data;
    }

    private long xorShift(long r) {
        r ^= r << 13;
        r ^= r >>> 7;
        r ^= r << 17;
        return r;
    }
}


