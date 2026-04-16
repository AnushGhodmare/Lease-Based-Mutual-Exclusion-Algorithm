# Lease-Based Mutual Exclusion Simulator

A Java Swing simulation of the **Lease-Based Mutual Exclusion Algorithm** — a distributed systems technique where a central coordinator grants time-limited "leases" to processes before they can enter the critical section.

---

## 📸 What It Shows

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
| ■ Stop | Pause all processes |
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

## 📁 File Structure

```
.
└── LeaseMutualExclusion.java   # Single-file simulation (all classes included)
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
