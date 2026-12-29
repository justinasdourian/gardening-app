export type Sowing = "sown" | "planted";

/** What a phone asks about, cleaned so that the same question always reads the same. */
export interface Question {
  crop: string;
  /** Empty when the planting has none. */
  variety: string;
  sowing: Sowing;
  /** The USDA zone number without its letter. */
  zone: number;
}
