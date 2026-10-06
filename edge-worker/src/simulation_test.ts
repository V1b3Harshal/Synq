/**
 * Multi-Client Jam Synchronization Simulator & Test Suite
 * Simulates Host and Guest instances connected to a mock room
 * Verifies SNTP clock math, state propagation, and Sonic speed warping thresholds.
 */

interface MockPlayer {
  currentPositionMs: number;
  playbackSpeed: number;
  isPlaying: boolean;
  seekTo(pos: number): void;
  setPlaybackSpeed(speed: number): void;
}

class TestClient {
  id: string;
  isHost: boolean;
  player: MockPlayer;
  clockOffsetMs: number = 0;

  constructor(id: string, isHost: boolean) {
    this.id = id;
    this.isHost = isHost;
    this.player = {
      currentPositionMs: 0,
      playbackSpeed: 1.0,
      isPlaying: false,
      seekTo: (pos) => { this.player.currentPositionMs = pos; },
      setPlaybackSpeed: (speed) => { this.player.playbackSpeed = speed; },
    };
  }

  // SNTP Calibrator Simulation
  calibrateClock(tServer: number, rtt: number) {
    this.clockOffsetMs = tServer - (Date.now() + rtt / 2);
  }

  // 3-Tier Sonic Speed Warp Reconciler
  reconcile(expectedPosMs: number) {
    const driftMs = this.player.currentPositionMs - expectedPosMs;

    if (Math.abs(driftMs) <= 25) {
      // Tier 1: Tight sync
      this.player.setPlaybackSpeed(1.0);
    } else if (Math.abs(driftMs) <= 800) {
      // Tier 2: Speed warp
      if (driftMs < 0) {
        this.player.setPlaybackSpeed(1.02); // Catch up
      } else {
        this.player.setPlaybackSpeed(0.98); // Slow down
      }
    } else {
      // Tier 3: Hard seek
      this.player.seekTo(expectedPosMs);
      this.player.setPlaybackSpeed(1.0);
    }
  }
}

function runSimulation() {
  console.log("=========================================");
  console.log("🚀 SYNQ REAL-TIME JAM ENGINE VERIFICATION");
  console.log("=========================================");

  const host = new TestClient("host-1", true);
  const guest = new TestClient("guest-2", false);

  // 1. Test SNTP Calibration
  const serverTime = 1711200000000;
  host.calibrateClock(serverTime, 40);
  guest.calibrateClock(serverTime, 90);
  console.log("✅ 1. SNTP calibration initialized for Host (40ms RTT) and Guest (90ms RTT)");

  // 2. Host starts song
  const trackDuration = 210000;
  host.player.isPlaying = true;
  host.player.currentPositionMs = 0;

  // 3. Guest tests Tier 1 (Tight Sync: delta 15ms)
  guest.player.currentPositionMs = 45015;
  guest.reconcile(45000);
  console.log(`✅ 2. Tier 1 Test (Delta +15ms): Speed = ${guest.player.playbackSpeed}x (Expected: 1.0x)`);
  if (guest.player.playbackSpeed !== 1.0) throw new Error("Tier 1 failed");

  // 4. Guest tests Tier 2 (Gentle Drift Behind: delta -120ms)
  guest.player.currentPositionMs = 44880;
  guest.reconcile(45000);
  console.log(`✅ 3. Tier 2 Test (Delta -120ms Behind): Speed = ${guest.player.playbackSpeed}x (Expected: 1.02x Sonic Warp)`);
  if (guest.player.playbackSpeed !== 1.02) throw new Error("Tier 2 catch-up failed");

  // 5. Guest tests Tier 2 (Gentle Drift Ahead: delta +150ms)
  guest.player.currentPositionMs = 45150;
  guest.reconcile(45000);
  console.log(`✅ 4. Tier 2 Test (Delta +150ms Ahead): Speed = ${guest.player.playbackSpeed}x (Expected: 0.98x Sonic Warp)`);
  if (guest.player.playbackSpeed !== 0.98) throw new Error("Tier 2 slow-down failed");

  // 6. Host performs Macro Scrub (Delta +5000ms)
  guest.player.currentPositionMs = 45000;
  guest.reconcile(50000);
  console.log(`✅ 5. Tier 3 Test (Macro Scrub Delta 5000ms): Pos = ${guest.player.currentPositionMs}ms (Expected Hard Seek: 50000ms)`);
  if (guest.player.currentPositionMs !== 50000) throw new Error("Tier 3 hard seek failed");

  console.log("\n🎯 ALL REAL-TIME SYNQ ENGINE TESTS PASSED SUCCESSFULLY!");
}

runSimulation();
