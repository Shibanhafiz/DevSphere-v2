const levels = [
  "bg-slate-100",
  "bg-emerald-100",
  "bg-emerald-300",
  "bg-emerald-500",
  "bg-emerald-700",
];

export default function Heatmap({ weeks, compact = false }) {
  return (
    <div className="max-w-full overflow-x-auto pb-1">
      <div className={`flex min-w-max gap-[3px] ${compact ? "gap-[2px]" : "gap-[3px]"}`} role="img" aria-label="Contribution activity over the past year">
        {weeks.map((week, weekIndex) => (
          <div className={`flex flex-col ${compact ? "gap-[2px]" : "gap-[3px]"}`} key={weekIndex}>
            {week.map((day) => (
              <span
                key={day.date}
                title={`${day.count} contributions on ${day.date}`}
                className={`${levels[day.level]} ${compact ? "h-[9px] w-[9px] rounded-[2px]" : "h-[11px] w-[11px] rounded-[3px]"}`}
              />
            ))}
          </div>
        ))}
      </div>
    </div>
  );
}
