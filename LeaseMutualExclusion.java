import java.util.concurrent.atomic.AtomicBoolean;

class LeaseManager {
private long leaseTime = 0; private long startTime = 0;
private AtomicBoolean isLocked = new AtomicBoolean(false);

public synchronized boolean requestLease(String process, long duration) { long currentTime = System.currentTimeMillis();

if (!isLocked.get() || (currentTime - startTime) > leaseTime) { isLocked.set(true);
leaseTime = duration; startTime = currentTime;

System.out.println("Lease granted to " + process); return true;
} else {
System.out.println(process + " waiting..."); return false;
}
}

public synchronized void releaseLease(String process) { isLocked.set(false);
System.out.println(process + " released lease");
}
}

public class LeaseBasedSimulation {
public static void main(String[] args) throws InterruptedException { LeaseManager manager = new LeaseManager();

if (manager.requestLease("P1", 3000)) {
 
Thread.sleep(2000); manager.releaseLease("P1");
}

if (manager.requestLease("P2", 3000)) { manager.releaseLease("P2");
}
}
}
