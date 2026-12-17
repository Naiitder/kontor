import logo from "@/assets/kontor-logo-64.png";
import { Button } from "@/components/ui/button";

export default function App() {
  return (
    <main className="flex min-h-screen flex-col items-center justify-center gap-6 bg-zinc-50">
      <div className="flex items-center gap-3 rounded-xl bg-zinc-950 px-5 py-4">
        <img src={logo} alt="" className="size-10" />
        <div className="flex flex-col leading-tight">
          <span className="font-display text-xl font-bold text-white">
            Kontor
          </span>
          <span className="text-sm text-purple-400">Insights</span>
        </div>
      </div>
      <p className="text-zinc-600">
        Setup ready ·{" "}
        <span className="font-mono text-sm">CHF 4’812’180.00</span>
      </p>
      <Button>Primary action</Button>
    </main>
  );
}
