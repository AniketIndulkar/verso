/* eslint-disable */
/** Generated from JSON Schema. Do not edit. */

export interface CallCard {
  title: string;
  /**
   * @maxItems 3
   */
  got_it: [] | [string] | [string, string] | [string, string, string];
  /**
   * @maxItems 3
   */
  still_fuzzy: [] | [string] | [string, string] | [string, string, string];
  one_line_summary: string;
  key_quote: string;
}
