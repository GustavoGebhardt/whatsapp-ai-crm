import { describe, expect, it } from "vitest";
import { ApiRequestError } from "./api";

describe("ApiRequestError", () => {
  it("keeps status and code for UI error states", () => {
    const error = new ApiRequestError(401, "UNAUTHORIZED", "Autenticação necessária.");
    expect(error.status).toBe(401);
    expect(error.code).toBe("UNAUTHORIZED");
    expect(error.message).toContain("Autenticação");
  });
});
