// DSH Watch 演示工具：生成一份带进度的终端报告
// 用法: node demo-tool.mjs
import { setTimeout as sleep } from "node:timers/promises";

const STEPS = [
  ["解析演示参数", "Collecting parameters…", 6],
  ["扫描工作区", "Scanning workspace files…", 8],
  ["分析会话数据", "Analyzing session events…", 10],
  ["计算统计指标", "Computing metrics…", 7],
  ["生成最终报告", "Rendering report…", 5],
];

console.log("========================================");
console.log("  DSH Watch DEMO REPORT");
console.log("  MAGI supervision: active (Tokyo-3)");
console.log("========================================");

let total = 0;
for (const [name, detail, secs] of STEPS) {
  total += secs;
  process.stdout.write(`\n[${name}]\n  ${detail}\n`);
  const bar = 24;
  for (let i = 1; i <= bar; i++) {
    await sleep(Math.round((secs * 1000) / bar));
    process.stdout.write(`\r  [${"#".repeat(i)}${".".repeat(bar - i)}] ${Math.round((i / bar) * 100)}%  `);
  }
  process.stdout.write(`\r  [${"#".repeat(bar)}] 100% done ✓\n`);
}

await sleep(800);
console.log("\n========================================");
console.log("  REPORT COMPLETE — sync rate 100%");
console.log(`  total runtime: ${total}s | steps: ${STEPS.length}`);
console.log("========================================");
