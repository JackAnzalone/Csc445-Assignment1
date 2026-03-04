public class StatsObject {
    String host;
    int port;
    int rttSize;
    double RttTime;
    double throughputRate; //bits per second
    int chunkSize;
    int chunkCount;
    enum type {RTT, THPT};
    type testType;
    int iterationCount;

    public void setHostname(String hostname) {this.host = hostname;}
    public void setPortNum(int port) {this.port = port;}
    public void setRttTime(double time) {this.RttTime = time;}
    public void setThroughputRate(double rate) {this.throughputRate = rate;}

    public void setRttInfo(String host, int port, int size, double time, int it) {
        this.host = host;
        this.port = port;
        this.rttSize = size;
        this.RttTime = time;
        this.iterationCount = it;
    }

    public void setThroughputInfo(String host, int port, int chunkSize, int chunkCount, double rate) {
        this.host = host;
        this.port = port;
        this.chunkSize = chunkSize;
        this.chunkCount = chunkCount;
        this.throughputRate = rate;
    }

    public String getHost() {return this.host;}
    public int getPort() {return this.port;}
    public double getRttTime() {return this.RttTime;}
    public double getThroughputRate() {return this.throughputRate;}


}
