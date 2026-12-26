import { z } from 'zod';

export const IstDateSchema = z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'Invalid IstDate (YYYY-MM-DD)');

export const SyncOpSchema = z.enum(['UPSERT', 'DELETE']);

export const DayModeSchema = z.enum(['NORMAL', 'CRUNCH', 'FLOOR', 'REST']);

export const LogSourceSchema = z.enum(['LOG_NOW', 'CUSTOM_TIME']);

export const StudyPhaseSchema = z.enum([
  'BASE_MATH_A',
  'BASE_MATH_B',
  'BRANCH_A_JULY_SPRINT',
  'CBSE_PASSED_5_OF_6',
  'BRANCH_B_2028_FLOOR',
  'BRANCH_B_SEP_OCT',
  'BRANCH_B_NOV_DEC',
  'BRANCH_B_JAN_2028',
  'BRANCH_B_EXAMS_FEB_MAR_2028',
]);

export const ScheduleTierSchema = z.enum(['TIER_2_PRE_JOB', 'TIER_1_JOB_CBSE']);

export const LanguagePhaseSchema = z.enum(['KO_P1', 'KO_P2', 'JP_P3']);

export const PillarSchema = z.enum(['CBSE', 'LANGUAGE', 'OTHER', 'TECH', 'FINANCE']);

export const SessionKindSchema = z.enum([
  'VIDEO',
  'SOLVE',
  'SOLVE_PEN',
  'SOLVE_NO_PEN',
  'MOCK',
  'REVIEW',
  'CONCEPT',
  'ANKI',
  'IMMERSION',
  'READING',
  'OUTPUT',
  'CUSTOM',
  'OTHER',
]);

export const AnkiBrakeStateSchema = z.enum(['NORMAL_CARDS', 'NEW_CARDS_LOCKED']);

export const ErrorStatusSchema = z.enum([
  'PENDING_RESOLVE',
  'MASTERED',
  'ARCHIVED_DELETED_SYLLABUS',
]);

export const MistakeTypeSchema = z.enum(['CONCEPT', 'CALCULATION', 'PEEKED', 'FORMAT']);

export const ChapterStatusSchema = z.enum([
  'LOCKED_ORDER',
  'NOT_STARTED',
  'IN_PROGRESS',
  'PRACTICED',
  'DELETED_2028',
]);

export const ChapterPhaseGroupSchema = z.enum([
  'PHASE_A_NON_CALC',
  'PHASE_B_CALC',
  'STANDARD',
]);

export const DeadlineSeveritySchema = z.enum([
  'NONE',
  'HEADS_UP',
  'PING',
  'RED_ALERT',
  'FINAL_CHECK',
]);

export const DeadlineWindowSchema = z.enum(['JULY_2027_SUPP', 'CBSE_2028_PRIVATE']);

// --- Entity Payloads (1:1 with SyncContracts.kt) ---

export const DailyStatePayloadSchema = z.object({
  date: IstDateSchema,
  dayMode: DayModeSchema,
  tierSnapshot: ScheduleTierSchema,
  studyPhaseSnapshot: StudyPhaseSchema,
  notes: z.string().default(''),
  updatedAtMs: z.number().int().nonnegative(),
});

export const StudySessionPayloadSchema = z.object({
  id: z.string().min(1),
  date: IstDateSchema,
  pillar: PillarSchema,
  subjectId: z.string().nullable().optional().default(null),
  chapterId: z.string().nullable().optional().default(null),
  mode: SessionKindSchema,
  durationSec: z.number().int().nonnegative(),
  penVerified: z.boolean(),
  loggedAtMs: z.number().int().nonnegative().optional().default(0),
  loggedHourIst: z.number().int().min(0).max(23).optional().default(0),
  modeTag: DayModeSchema.optional().default('NORMAL'),
  customLabel: z.string().nullable().optional().default(null),
  note: z.string().optional().default(''),
  scheduledBlockId: z.string().nullable().optional().default(null),
  logSource: LogSourceSchema.optional().default('LOG_NOW'),
  timeVarianceMin: z.number().int().min(0).max(180).optional().default(0),
  createdAtMs: z.number().int().nonnegative(),
  updatedAtMs: z.number().int().nonnegative(),
  deletedAtMs: z.number().int().nonnegative().nullable().optional().default(null),
});

export const ScheduleBlockPayloadSchema = z.object({
  id: z.string().min(1),
  window: z.enum(['MORNING', 'MIDDAY', 'EVENING', 'NIGHT']),
  startTimeIst: z.string().regex(/^\d{2}:\d{2}$/),
  title: z.string().min(1),
  pillar: PillarSchema,
  defaultKind: SessionKindSchema,
  targetMin: z.number().int().nonnegative(),
  daysMask: z.enum(['ALL', 'WEEKDAY', 'WEEKEND']),
  isEnabled: z.boolean(),
  sortOrder: z.number().int().nonnegative(),
  updatedAtMs: z.number().int().nonnegative(),
  deletedAtMs: z.number().int().nonnegative().nullable().optional().default(null),
});

export const CbseSubjectPayloadSchema = z.object({
  id: z.string().min(1),
  name: z.string().min(1),
  practicalBanked: z.number().int().nonnegative(),
  practicalMax: z.number().int().positive(),
  theoryMax: z.number().int().positive(),
  minPassTheory: z.number().int().nonnegative(),
  baselineMay2026: z.number().int().nonnegative(),
  targetTheoryMin: z.number().int().nonnegative(),
  targetTheoryMax: z.number().int().nonnegative(),
  practicalCarryVerified: z.boolean(),
  updatedAtMs: z.number().int().nonnegative(),
});

export const CbseChapterPayloadSchema = z.object({
  id: z.string().min(1),
  subjectId: z.string().min(1),
  phaseGroup: ChapterPhaseGroupSchema,
  attackOrder: z.number().int().nonnegative(),
  title: z.string().min(1),
  unitWeight: z.number().int().nonnegative(),
  status: ChapterStatusSchema,
  updatedAtMs: z.number().int().nonnegative(),
});

export const MockExamPayloadSchema = z.object({
  id: z.string().min(1),
  subjectId: z.string().min(1),
  date: IstDateSchema,
  durationSec: z.number().int().nonnegative(),
  score: z.number().nonnegative(),
  maxScore: z.number().positive(),
  paperRef: z.string(),
  updatedAtMs: z.number().int().nonnegative(),
  deletedAtMs: z.number().int().nonnegative().nullable().optional().default(null),
});

export const ErrorEntryPayloadSchema = z.object({
  id: z.string().min(1),
  subjectId: z.string().min(1),
  chapterId: z.string().min(1),
  promptRef: z.string().min(1),
  mistakeType: MistakeTypeSchema,
  note: z.string().default(''),
  photoLocalPath: z.string().nullable().optional().default(null),
  createdDateIst: IstDateSchema,
  dueResolveAt: IstDateSchema,
  status: ErrorStatusSchema,
  resolveAttempts: z.number().int().nonnegative(),
  lastResolvedAt: IstDateSchema.nullable().optional().default(null),
  updatedAtMs: z.number().int().nonnegative(),
});

export const AnkiSnapshotPayloadSchema = z.object({
  id: z.string().min(1),
  date: IstDateSchema,
  deckName: z.string().min(1),
  source: z.string().min(1),
  baselineRemainingCount: z.number().int().nullable().optional().default(null),
  latestRemainingCount: z.number().int().nullable().optional().default(null),
  cpDurationSec: z.number().int().nonnegative(),
  manualDurationSec: z.number().int().nonnegative(),
  durationSec: z.number().int().nonnegative(),
  newCount: z.number().int().nonnegative(),
  reviewCount: z.number().int().nonnegative(),
  correctCount: z.number().int().nonnegative(),
  lapsesCount: z.number().int().nonnegative(),
  updatedAtMs: z.number().int().nonnegative(),
});

export const LangConfigPayloadSchema = z.object({
  id: z.literal(1).default(1),
  activePhase: LanguagePhaseSchema,
  activeTier: ScheduleTierSchema,
  totalKoBaseSec: z.number().int().nonnegative(),
  totalJpBaseSec: z.number().int().nonnegative(),
  brakeState: AnkiBrakeStateSchema,
  brakeLastEvaluatedDate: IstDateSchema.nullable().optional().default(null),
  comebackRemainingDays: z.number().int().nonnegative(),
  comebackLastDecrementedDate: IstDateSchema.nullable().optional().default(null),
  updatedAtMs: z.number().int().nonnegative(),
});

export const LangBlockPayloadSchema = z.object({
  id: z.string().min(1),
  date: IstDateSchema,
  blockKey: z.string().min(1),
  completed: z.boolean(),
  durationSec: z.number().int().nonnegative(),
  updatedAtMs: z.number().int().nonnegative(),
});

export const DeadlinePayloadSchema = z.object({
  id: z.string().min(1),
  windowGroup: DeadlineWindowSchema,
  title: z.string().min(1),
  targetDateIst: IstDateSchema,
  escalationLevel: DeadlineSeveritySchema,
  checklistJson: z.string(),
  acknowledgedAtMs: z.number().int().nonnegative().nullable().optional().default(null),
  updatedAtMs: z.number().int().nonnegative(),
});

// --- Discriminated Union (@JsonClassDiscriminator("entityType")) ---

export const SyncMutationInputSchema = z.discriminatedUnion('entityType', [
  z.object({
    clientMutationId: z.string().uuid(),
    entityType: z.literal('daily_state'),
    op: z.literal('UPSERT').default('UPSERT'),
    baseUpdatedAtMs: z.number().int().nonnegative(),
    payload: DailyStatePayloadSchema,
  }),
  z.object({
    clientMutationId: z.string().uuid(),
    entityType: z.literal('study_session'),
    op: SyncOpSchema,
    baseUpdatedAtMs: z.number().int().nonnegative(),
    payload: StudySessionPayloadSchema,
  }),
  z.object({
    clientMutationId: z.string().uuid(),
    entityType: z.literal('cbse_subject'),
    op: z.literal('UPSERT').default('UPSERT'),
    baseUpdatedAtMs: z.number().int().nonnegative(),
    payload: CbseSubjectPayloadSchema,
  }),
  z.object({
    clientMutationId: z.string().uuid(),
    entityType: z.literal('cbse_chapter'),
    op: z.literal('UPSERT').default('UPSERT'),
    baseUpdatedAtMs: z.number().int().nonnegative(),
    payload: CbseChapterPayloadSchema,
  }),
  z.object({
    clientMutationId: z.string().uuid(),
    entityType: z.literal('mock_exam'),
    op: SyncOpSchema,
    baseUpdatedAtMs: z.number().int().nonnegative(),
    payload: MockExamPayloadSchema,
  }),
  z.object({
    clientMutationId: z.string().uuid(),
    entityType: z.literal('error_entry'),
    op: z.literal('UPSERT').default('UPSERT'),
    baseUpdatedAtMs: z.number().int().nonnegative(),
    payload: ErrorEntryPayloadSchema,
  }),
  z.object({
    clientMutationId: z.string().uuid(),
    entityType: z.literal('anki_snapshot'),
    op: z.literal('UPSERT').default('UPSERT'),
    baseUpdatedAtMs: z.number().int().nonnegative(),
    payload: AnkiSnapshotPayloadSchema,
  }),
  z.object({
    clientMutationId: z.string().uuid(),
    entityType: z.literal('lang_config'),
    op: z.literal('UPSERT').default('UPSERT'),
    baseUpdatedAtMs: z.number().int().nonnegative(),
    payload: LangConfigPayloadSchema,
  }),
  z.object({
    clientMutationId: z.string().uuid(),
    entityType: z.literal('lang_block'),
    op: z.literal('UPSERT').default('UPSERT'),
    baseUpdatedAtMs: z.number().int().nonnegative(),
    payload: LangBlockPayloadSchema,
  }),
  z.object({
    clientMutationId: z.string().uuid(),
    entityType: z.literal('deadline'),
    op: z.literal('UPSERT').default('UPSERT'),
    baseUpdatedAtMs: z.number().int().nonnegative(),
    payload: DeadlinePayloadSchema,
  }),
  z.object({
    clientMutationId: z.string().uuid(),
    entityType: z.literal('schedule_block'),
    op: SyncOpSchema,
    baseUpdatedAtMs: z.number().int().nonnegative(),
    payload: ScheduleBlockPayloadSchema,
  }),
]);

export type SyncMutationInput = z.infer<typeof SyncMutationInputSchema>;

export const SyncPushRequestSchema = z.object({
  mutations: z.array(SyncMutationInputSchema).max(50),
});

export type MutationAckStatus =
  | 'APPLIED'
  | 'ALREADY_APPLIED'
  | 'CONFLICT_LOGGED'
  | 'RETRYABLE_ERROR'
  | 'TERMINAL_ERROR';

export interface MutationAck {
  clientMutationId: string;
  status: MutationAckStatus;
  errorCode?: string | null;
  errorMessage?: string | null;
  serverRecordJson?: string | null;
}

export interface SyncRecord {
  entityType: string;
  entityId: string;
  updatedAtMs: number;
  payloadJson: string;
}

/**
 * Recursively sorts object keys for deterministic canonical JSON serialization.
 */
export function canonicalizeJson(value: unknown): string {
  if (value === null || typeof value !== 'object') {
    return JSON.stringify(value);
  }
  if (Array.isArray(value)) {
    return `[${value.map((item) => canonicalizeJson(item)).join(',')}]`;
  }
  const obj = value as Record<string, unknown>;
  const keys = Object.keys(obj).sort();
  const entries = keys
    .filter((k) => obj[k] !== undefined)
    .map((k) => `${JSON.stringify(k)}:${canonicalizeJson(obj[k])}`);
  return `{${entries.join(',')}}`;
}

/**
 * Computes SHA-256 hex digest of canonicalized { entityType, op, payload }.
 */
export async function computeCanonicalHash(input: {
  entityType: string;
  op: string;
  payload: unknown;
}): Promise<string> {
  const canonical = canonicalizeJson(input);
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(canonical));
  const bytes = new Uint8Array(digest);
  return Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
}
