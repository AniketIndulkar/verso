/* eslint-disable */
/** Generated from JSON Schema. Do not edit. */

export interface QuestionSet {
  /**
   * @minItems 3
   * @maxItems 3
   */
  questions: [
    Question & {
      type?: "recall";
      [k: string]: unknown;
    },
    Question & {
      type?: "inference";
      [k: string]: unknown;
    },
    Question & {
      type?: "main_idea";
      [k: string]: unknown;
    }
  ];
}
export interface Question {
  id: string;
  type: "recall" | "inference" | "main_idea";
  question: string;
  /**
   * @minItems 1
   * @maxItems 3
   */
  key_points: [string] | [string, string] | [string, string, string];
  evidence_quote: string;
  /**
   * @minItems 4
   * @maxItems 4
   */
  choices: [string, string, string, string];
  correct_index: number;
}
