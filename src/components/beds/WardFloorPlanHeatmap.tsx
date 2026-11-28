import React, { useMemo } from 'react';
import {
  BedDouble,
  Wind,
  Activity,
  Shield,
  CheckCircle2,
  UserCheck,
  Sparkles,
  Wrench,
  Layers,
  Gauge,
  Users,
} from 'lucide-react';
import { BedStatus, HospitalBed, HospitalWard } from '../../types/hospital';
import { useTheme } from '../../context/ThemeContext';

interface WardFloorPlanHeatmapProps {
  wards: HospitalWard[];
  beds: HospitalBed[];
  allScopedBeds: HospitalBed[];
  statusFilter: 'ALL' | BedStatus;
  onStatusFilterChange: (status: 'ALL' | BedStatus) => void;
  onSelectBed: (bed: HospitalBed) => void;
}

interface HeatmapStyleSpec {
  label: string;
  shortDesc: string;
  tileBg: string;
  tileBorder: string;
  badgeBg: string;
  badgeText: string;
  iconBg: string;
  textPrimary: string;
  textSecondary: string;
  swatchColor: string;
  Icon: React.FC<{ className?: string }>;
}

const HEATMAP_STATUS_SPECS: Record<BedStatus, HeatmapStyleSpec> = {
  Available: {
    label: 'Available',
    shortDesc: 'Ready for placement',
    tileBg: 'bg-emerald-50/90 hover:bg-emerald-100/80',
    tileBorder: 'border-emerald-400 hover:border-emerald-600',
    badgeBg: 'bg-emerald-700',
    badgeText: 'text-white',
    iconBg: 'bg-emerald-100 text-emerald-800 border-emerald-300',
    textPrimary: 'text-emerald-950',
    textSecondary: 'text-emerald-800',
    swatchColor: '#059669',
    Icon: CheckCircle2,
  },
  Occupied: {
    label: 'Occupied',
    shortDesc: 'Active inpatient',
    tileBg: 'bg-indigo-50/95 hover:bg-indigo-100/85',
    tileBorder: 'border-indigo-400 hover:border-indigo-700',
    badgeBg: 'bg-indigo-900',
    badgeText: 'text-white',
    iconBg: 'bg-indigo-900 text-white border-indigo-900',
    textPrimary: 'text-indigo-950',
    textSecondary: 'text-indigo-800',
    swatchColor: '#3730A3',
    Icon: UserCheck,
  },
  Cleaning: {
    label: 'Cleaning',
    shortDesc: 'UV sanitization',
    tileBg: 'bg-amber-50/95 hover:bg-amber-100/85',
    tileBorder: 'border-amber-400 hover:border-amber-600',
    badgeBg: 'bg-amber-700',
    badgeText: 'text-white',
    iconBg: 'bg-amber-100 text-amber-900 border-amber-300',
    textPrimary: 'text-amber-950',
    textSecondary: 'text-amber-900',
    swatchColor: '#B45309',
    Icon: Sparkles,
  },
  Maintenance: {
    label: 'Out of Service',
    shortDesc: 'Biomedical hold',
    tileBg: 'bg-rose-50/95 hover:bg-rose-100/85',
    tileBorder: 'border-rose-400 hover:border-rose-600',
    badgeBg: 'bg-rose-700',
    badgeText: 'text-white',
    iconBg: 'bg-rose-100 text-rose-900 border-rose-300',
    textPrimary: 'text-rose-950',
    textSecondary: 'text-rose-900',
    swatchColor: '#BE123C',
    Icon: Wrench,
  },
};

function parseFloorRank(floor: string): number {
  const match = floor.match(/\d+/);
  return match ? Number(match[0]) : 0;
}

export const WardFloorPlanHeatmap: React.FC<WardFloorPlanHeatmapProps> = ({
  wards,
  beds,
  allScopedBeds,
  statusFilter,
  onStatusFilterChange,
  onSelectBed,
}) => {
  const { isBlossom } = useTheme();

  const statusCounts = useMemo(() => {
    const counts: Record<BedStatus, number> = {
      Available: 0,
      Occupied: 0,
      Cleaning: 0,
      Maintenance: 0,
    };
    for (const b of allScopedBeds) {
      counts[b.status] += 1;
    }
    return counts;
  }, [allScopedBeds]);

  // Group visible wards by hospital floor (highest floor first, like an architectural elevation)
  const floorGroups = useMemo(() => {
    const map = new Map<string, HospitalWard[]>();
    for (const ward of wards) {
      const wardBeds = beds.filter((b) => b.wardId === ward.id);
      if (wardBeds.length === 0 && statusFilter !== 'ALL') continue;
      const existing = map.get(ward.floor) || [];
      existing.push(ward);
      map.set(ward.floor, existing);
    }

    return Array.from(map.entries()).sort(
      ([floorA], [floorB]) => parseFloorRank(floorB) - parseFloorRank(floorA)
    );
  }, [wards, beds, statusFilter]);

  return (
    <div className="space-y-5">
      {/* Real-Time Status Heatmap Legend & Interactive Filter Strip */}
      <section
        className={`rounded-3xl border p-4 sm:p-5 shadow-xs space-y-4 ${
          isBlossom
            ? 'border-[#C9A9B8] bg-[#FFFDFB]'
            : 'border-[#C5D3EB] bg-white'
        }`}
      >
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
          <div>
            <h2
              className={`text-base sm:text-lg font-bold ${
                isBlossom
                  ? 'text-[#2E2532] font-editorial'
                  : 'text-[#1A2130] font-display'
              }`}
            >
              Real-Time Ward Floor Plan &amp; Bed Status Heatmap
            </h2>
            <p className="text-xs text-[#564552] mt-0.5">
              Each bed bay updates color immediately on admission, transfer, discharge, or sanitization. Select any bay to update status or assign a patient.
            </p>
          </div>

          <button
            type="button"
            onClick={() => onStatusFilterChange('ALL')}
            className={`self-start lg:self-auto rounded-xl px-3.5 py-2 text-xs font-bold border transition-colors cursor-pointer tabular-nums ${
              statusFilter === 'ALL'
                ? isBlossom
                  ? 'bg-[#754C68] border-[#754C68] text-white'
                  : 'bg-[#111A35] border-[#111A35] text-white'
                : isBlossom
                ? 'bg-[#FAF1E8] border-[#C9A9B8] text-[#2E2532] hover:bg-[#F5E9E8]'
                : 'bg-[#F4F7FC] border-[#C5D3EB] text-[#1A2130] hover:bg-[#E9EFF8]'
            }`}
          >
            Show All Bays ({allScopedBeds.length})
          </button>
        </div>

        {/* 4 Semantic Heatmap Status Legend Tiles */}
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-3">
          {(['Available', 'Occupied', 'Cleaning', 'Maintenance'] as BedStatus[]).map(
            (st) => {
              const spec = HEATMAP_STATUS_SPECS[st];
              const count = statusCounts[st];
              const pct = Math.round(
                (count / Math.max(1, allScopedBeds.length)) * 100
              );
              const isActive = statusFilter === st;
              const IconComp = spec.Icon;

              return (
                <button
                  key={st}
                  type="button"
                  onClick={() =>
                    onStatusFilterChange(isActive ? 'ALL' : st)
                  }
                  className={`rounded-2xl border-2 p-3 text-left transition-all cursor-pointer ${
                    spec.tileBg
                  } ${
                    isActive
                      ? `${spec.tileBorder} ring-2 ring-offset-1 ring-current`
                      : spec.tileBorder
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span
                      className={`inline-flex items-center gap-1.5 text-xs font-bold ${spec.textPrimary}`}
                    >
                      <span
                        className="h-2.5 w-2.5 rounded-xs shrink-0"
                        style={{ backgroundColor: spec.swatchColor }}
                      />
                      <span>{spec.label}</span>
                    </span>
                    <IconComp className={`h-4 w-4 shrink-0 ${spec.textSecondary}`} />
                  </div>
                  <div className="mt-1.5 flex items-baseline justify-between gap-2">
                    <span
                      className={`font-mono text-xl font-extrabold tabular-nums ${spec.textPrimary}`}
                    >
                      {count}
                    </span>
                    <span
                      className={`font-mono text-[11px] font-bold tabular-nums ${spec.textSecondary}`}
                    >
                      {pct}% · {spec.shortDesc}
                    </span>
                  </div>
                </button>
              );
            }
          )}
        </div>

        {/* Cross-Ward Occupancy Density Heatmap Matrix */}
        <div
          className={`pt-3 border-t ${
            isBlossom ? 'border-[#EFE2E6]' : 'border-[#E2E9F5]'
          }`}
        >
          <div className="flex items-center justify-between text-[11px] font-bold uppercase tracking-wider text-[#414C66] mb-2">
            <span>Ward Capacity Heat Strip</span>
            <span className="font-mono">Live Bay Density</span>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-2">
            {wards.map((ward) => {
              const wBeds = allScopedBeds.filter((b) => b.wardId === ward.id);
              const occ = wBeds.filter((b) => b.status === 'Occupied').length;
              const avail = wBeds.filter((b) => b.status === 'Available').length;
              const pct = Math.round((occ / Math.max(1, wBeds.length)) * 100);

              const heatClass =
                pct >= 80
                  ? 'bg-rose-100 border-rose-300 text-rose-950'
                  : pct >= 50
                  ? 'bg-indigo-100 border-indigo-300 text-indigo-950'
                  : 'bg-emerald-100 border-emerald-300 text-emerald-950';

              return (
                <div
                  key={ward.id}
                  className={`rounded-xl border px-3 py-2 text-xs ${heatClass}`}
                >
                  <div className="font-bold truncate">{ward.type}</div>
                  <div className="flex items-baseline justify-between mt-1 font-mono">
                    <span className="text-sm font-extrabold tabular-nums">
                      {pct}%
                    </span>
                    <span className="text-[11px] font-semibold tabular-nums">
                      {avail} free
                    </span>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* Architectural Floor-by-Floor Wing & Bed Bay Floor Plan */}
      {floorGroups.length === 0 ? (
        <div
          className={`rounded-3xl border p-10 text-center ${
            isBlossom
              ? 'border-[#C9A9B8] bg-[#FFFDFB]'
              : 'border-[#C5D3EB] bg-white'
          }`}
        >
          <BedDouble className="h-8 w-8 mx-auto mb-2 opacity-60" />
          <p className="text-sm font-bold">No beds match the selected filter</p>
          <p className="text-xs opacity-75 mt-1">
            Reset the ward or status filter to inspect all hospital bed bays.
          </p>
        </div>
      ) : (
        <div className="space-y-6">
          {floorGroups.map(([floorName, floorWards]) => (
            <section
              key={floorName}
              className={`rounded-3xl border p-4 sm:p-6 space-y-5 shadow-xs ${
                isBlossom
                  ? 'border-[#C9A9B8] bg-[#FFFDFB]'
                  : 'border-[#C5D3EB] bg-white'
              }`}
            >
              {/* Floor Level Blueprint Banner */}
              <div
                className={`flex flex-wrap items-center justify-between gap-2 pb-3 border-b ${
                  isBlossom ? 'border-[#EFE2E6]' : 'border-[#E2E9F5]'
                }`}
              >
                <div className="flex items-center gap-2.5">
                  <span
                    className={`inline-flex h-8 w-8 items-center justify-center rounded-xl text-white ${
                      isBlossom ? 'bg-[#754C68]' : 'bg-[#202B52]'
                    }`}
                  >
                    <Layers className="h-4 w-4" />
                  </span>
                  <div>
                    <h3 className="text-sm sm:text-base font-bold">
                      {floorName} Architectural Floor Plan
                    </h3>
                    <p className="text-[11px] opacity-75">
                      {floorWards.map((w) => w.wing).join(' · ')}
                    </p>
                  </div>
                </div>

                <span className="font-mono text-xs font-bold tabular-nums opacity-80">
                  {floorWards.length}{' '}
                  {floorWards.length === 1 ? 'Clinical Wing' : 'Clinical Wings'}
                </span>
              </div>

              {/* Wards on this Floor */}
              <div className="space-y-5">
                {floorWards.map((ward) => {
                  const wardScopedBeds = allScopedBeds.filter(
                    (b) => b.wardId === ward.id
                  );
                  const visibleWardBeds = beds.filter(
                    (b) => b.wardId === ward.id
                  );
                  const occCount = wardScopedBeds.filter(
                    (b) => b.status === 'Occupied'
                  ).length;
                  const availCount = wardScopedBeds.filter(
                    (b) => b.status === 'Available'
                  ).length;
                  const occPct = Math.round(
                    (occCount / Math.max(1, wardScopedBeds.length)) * 100
                  );

                  return (
                    <div
                      key={ward.id}
                      className={`rounded-2xl border p-4 sm:p-5 space-y-4 ${
                        isBlossom
                          ? 'border-[#D9B9C8] bg-[#FAF1E8]/60'
                          : 'border-[#D5E0F2] bg-[#F8FAFE]'
                      }`}
                    >
                      {/* Ward Zone Header & Telemetry */}
                      <div className="flex flex-col md:flex-row md:items-center justify-between gap-3">
                        <div>
                          <div className="flex flex-wrap items-center gap-2">
                            <span
                              className={`rounded-lg px-2 py-0.5 font-mono text-[11px] font-bold ${
                                isBlossom
                                  ? 'bg-[#EAE2F3] text-[#2E2532]'
                                  : 'bg-[#E9EFF8] text-[#202B52]'
                              }`}
                            >
                              {ward.wing}
                            </span>
                            <h4 className="text-sm sm:text-base font-bold">
                              {ward.name}
                            </h4>
                          </div>
                          <div className="mt-1 flex flex-wrap items-center gap-3 text-[11px] opacity-80">
                            <span className="inline-flex items-center gap-1">
                              <Users className="h-3.5 w-3.5" />
                              Lead: {ward.headNurse}
                            </span>
                            <span>·</span>
                            <span className="inline-flex items-center gap-1 font-mono">
                              <Gauge className="h-3.5 w-3.5" />
                              O2 {ward.oxygenLinePsi} PSI
                            </span>
                            <span>·</span>
                            <span className="font-mono">
                              Ratio {ward.nurseRatio}
                            </span>
                          </div>
                        </div>

                        {/* Ward Live Heat Pill Summary */}
                        <div className="flex flex-wrap items-center gap-2 font-mono text-xs tabular-nums">
                          <span className="rounded-lg bg-emerald-100 border border-emerald-300 px-2.5 py-1 font-bold text-emerald-950">
                            {availCount} Available
                          </span>
                          <span className="rounded-lg bg-indigo-100 border border-indigo-300 px-2.5 py-1 font-bold text-indigo-950">
                            {occCount}/{wardScopedBeds.length} Occupied ({occPct}%)
                          </span>
                        </div>
                      </div>

                      {/* Spatial Bay Grid with Central Nursing Corridor Indicator */}
                      {visibleWardBeds.length === 0 ? (
                        <div className="rounded-xl border border-dashed border-slate-300 p-4 text-center text-xs opacity-75">
                          No bays in {ward.name} match the current status filter.
                        </div>
                      ) : (
                        <div className="space-y-2.5">
                          <div className="flex items-center gap-2 text-[10px] font-mono font-bold uppercase tracking-widest opacity-65">
                            <span className="h-px flex-1 bg-current opacity-30" />
                            <span>
                              {ward.wing} Nursing Corridor · {visibleWardBeds.length} Bed Bays
                            </span>
                            <span className="h-px flex-1 bg-current opacity-30" />
                          </div>

                          <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 xl:grid-cols-4 gap-3">
                            {visibleWardBeds.map((bed) => {
                              const spec = HEATMAP_STATUS_SPECS[bed.status];
                              const StatusIcon = spec.Icon;

                              return (
                                <button
                                  key={bed.id}
                                  type="button"
                                  onClick={() => onSelectBed(bed)}
                                  className={`group rounded-2xl border-2 p-3.5 text-left flex flex-col justify-between min-h-[116px] transition-all cursor-pointer shadow-2xs hover:shadow-md ${spec.tileBg} ${spec.tileBorder}`}
                                >
                                  <div className="flex items-start justify-between gap-2">
                                    <div className="flex items-center gap-2">
                                      <span
                                        className={`inline-flex h-7 w-7 shrink-0 items-center justify-center rounded-lg border ${spec.iconBg}`}
                                      >
                                        <BedDouble className="h-3.5 w-3.5" />
                                      </span>
                                      <span
                                        className={`font-mono text-sm font-extrabold tracking-tight tabular-nums ${spec.textPrimary}`}
                                      >
                                        {bed.bedNumber}
                                      </span>
                                    </div>

                                    <span
                                      className={`inline-flex items-center gap-1 rounded-md px-2 py-0.5 font-mono text-[10px] font-bold uppercase tracking-wider shrink-0 ${spec.badgeBg} ${spec.badgeText}`}
                                    >
                                      <StatusIcon className="h-3 w-3" />
                                      <span>{spec.label}</span>
                                    </span>
                                  </div>

                                  <div className="my-2.5">
                                    {bed.status === 'Occupied' && bed.patientName ? (
                                      <div className="rounded-xl bg-white/90 border border-indigo-200 px-2.5 py-1.5">
                                        <div className="text-xs font-bold text-indigo-950 truncate">
                                          {bed.patientName}
                                        </div>
                                        <div className="font-mono text-[10px] text-indigo-800 tabular-nums">
                                          Admitted {bed.admittedAt}
                                        </div>
                                      </div>
                                    ) : (
                                      <div
                                        className={`text-xs font-semibold ${spec.textSecondary}`}
                                      >
                                        {spec.shortDesc}
                                      </div>
                                    )}
                                  </div>

                                  <div className="flex items-center justify-between gap-1.5 pt-2 border-t border-black/10 text-[10px] font-mono font-bold">
                                    <div className="flex flex-wrap items-center gap-1">
                                      {bed.hasVentilator && (
                                        <span className="inline-flex items-center gap-0.5 rounded bg-white/85 px-1.5 py-0.5 text-slate-900 border border-black/10">
                                          <Wind className="h-2.5 w-2.5" />
                                          Vent
                                        </span>
                                      )}
                                      {bed.hasTelemetryMonitor && (
                                        <span className="inline-flex items-center gap-0.5 rounded bg-white/85 px-1.5 py-0.5 text-slate-900 border border-black/10">
                                          <Activity className="h-2.5 w-2.5" />
                                          ECG
                                        </span>
                                      )}
                                      {bed.isolationCapable && (
                                        <span className="inline-flex items-center gap-0.5 rounded bg-white/85 px-1.5 py-0.5 text-slate-900 border border-black/10">
                                          <Shield className="h-2.5 w-2.5" />
                                          Iso
                                        </span>
                                      )}
                                    </div>
                                    <span className={`${spec.textSecondary} opacity-80 group-hover:opacity-100`}>
                                      Manage →
                                    </span>
                                  </div>
                                </button>
                              );
                            })}
                          </div>
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>
            </section>
          ))}
        </div>
      )}
    </div>
  );
};
