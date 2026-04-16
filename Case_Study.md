# Lease-Based Mutual Exclusion Simulator

A Java Swing simulation of the **Lease-Based Mutual Exclusion Algorithm** — a distributed systems technique where a central coordinator grants time-limited "leases" to processes before they can enter the critical section.

---

## 📸 Simulation Output

![Simulation Output](Output.png)

> *Live simulation showing 4 processes competing for the critical section. Process 2 previously held the lease (1 CS entry), while Processes 0, 1, and 3 are in the WAITING state. The lease bar shows 4730 ms remaining for the current holder (Process 3).*

---

## 🎨 What It Shows

| Colour | Meaning |
|--------|---------|
| 🔵 Dark Blue | Process is **Idle** |
| 🟠 Orange | Process is **Requesting** a lease |
| 🟢 Green | Process is **Inside the Critical Section** |
| 🔴 Red | Process is **Waiting** in the queue |

A live progress bar shows the remaining time on the current lease.

---

## 🧠 How the Algorithm Works

1. A process that wants to enter the **Critical Section** sends a lease request to the **Coordinator**.
2. The Coordinator grants a **time-limited lease** to one process at a time.
3. While the lease is valid, only the lease holder may execute in the critical section.
4. When the process is done (or the lease expires), the Coordinator grants the lease to the next waiting process.
5. This prevents starvation and guarantees **mutual exclusion**.

---

## 🚀 Getting Started

### Prerequisites
- Java 8 or higher (JDK)

### Compile

```bash
javac LeaseMutualExclusion.java
```

### Run

```bash
java LeaseMutualExclusion
```

---

## 🎮 Controls

| Button | Action |
|--------|--------|
| ▶ Start | Begin the simulation with 4 concurrent processes |
| ■ Stop  | Pause all processes |
| ↺ Reset | Clear all state and the event log |

---

## ⚙️ Configuration

You can tweak these constants at the top of `LeaseMutualExclusion.java`:

```java
static final int NUM_PROCESSES  = 4;      // Number of competing processes
static final int LEASE_DURATION = 5_000;  // Lease duration in milliseconds
static final int REQUEST_WAIT   = 1_500;  // Idle time between requests
static final int CS_WORK_TIME   = 2_000;  // Time spent in critical section
```

---

## 🔬 Case Study

### Scenario: 4 Processes Competing for a Shared Resource

The output screenshot above captures a real simulation run. Here is a step-by-step breakdown of what happened.

---

### Timeline of Events

```
[22:01:59]  Simulation started — 4 processes launched
[22:02:01]  P2 requests lease  →  GRANTED immediately (no contention yet)
[22:02:01]  P2 enters Critical Section (lease valid for 5000 ms)
[22:02:01]  P3 requests lease  →  WAITING  (queue pos: 1)
[22:02:02]  P1 requests lease  →  WAITING  (queue pos: 2)
[22:02:02]  P0 requests lease  →  WAITING  (queue pos: 3)
[22:02:03]  P2 releases lease  →  exits Critical Section
[22:02:03]  P3 automatically granted lease (promoted from queue pos 1)
[22:02:03]  P1 → queue pos: 2  |  P0 → queue pos: 2  (updated positions)
```

---

### Observations

#### 1. First-Come-First-Served (FIFO) Ordering
When P2 released the lease, the coordinator immediately promoted **P3** (queue position 1) — not P1 or P0. This confirms the FIFO wait queue enforces fair ordering.

#### 2. Mutual Exclusion Guaranteed
At no point in the event log do two processes hold the lease simultaneously. P2 was the sole occupant of the critical section while P0, P1, and P3 waited in queue.

#### 3. Lease Countdown
The progress bar shows **4730 ms remaining** for Process 3's lease at the moment of the screenshot — meaning Process 3 had received the lease approximately 270 ms earlier, consistent with the handoff from P2.

#### 4. No Starvation
All processes eventually get their turn. The FIFO queue ensures every waiting process advances one position each time a lease is released, so no process waits indefinitely.

#### 5. CS Entry Counter
Process 2 shows **CS entries: 1** while all others show 0 — accurately reflecting that only P2 had completed a full critical section entry and exit by the time of the screenshot.

---

### Key Metrics from This Run

| Metric | Value |
|--------|-------|
| Lease duration configured | 5000 ms |
| Approx. time P2 held lease | ~2000 ms (CS work time) |
| Processes waiting simultaneously | 3 (P0, P1, P3) |
| Queue order at peak contention | P3 → P1 → P0 |
| Mutual exclusion violations | **0** |

---

### What Would Happen if a Process Crashed?

If P3 crashed while holding the lease, the lease would naturally **expire after 5000 ms**. The coordinator would then grant the lease to the next process in the queue (P1), ensuring the system stays live without manual intervention. This fault-tolerance is the core advantage of **lease-based** over traditional **lock-based** mutual exclusion.

---

## 📁 File Structure

```
.
├── LeaseMutualExclusion.java   # Single-file simulation (all classes included)
├── Output.png                  # Sample simulation screenshot
└── README.md
```

---

## 📚 Concepts Demonstrated

- **Mutual Exclusion** — only one process in the critical section at a time
- **Lease expiry** — automatic release if a process crashes or stalls
- **FIFO wait queue** — fair ordering of waiting processes
- **Coordinator-based** — centralised lease server (single point of control)

---

## 📝 License

MIT License — free to use and modify.
