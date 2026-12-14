import { afterEach, describe, expect, it, vi } from "vitest";
import { copyTextToClipboard } from "../clipboard";

describe("copyTextToClipboard", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it("returns false for empty text without touching clipboard APIs", async () => {
    const writeText = vi.fn();
    vi.stubGlobal("navigator", { clipboard: { writeText } });
    vi.stubGlobal("window", { isSecureContext: true });

    await expect(copyTextToClipboard("")).resolves.toBe(false);
    expect(writeText).not.toHaveBeenCalled();
  });

  it("uses navigator.clipboard.writeText in a secure context", async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    vi.stubGlobal("navigator", { clipboard: { writeText } });
    vi.stubGlobal("window", { isSecureContext: true });

    await expect(copyTextToClipboard("VIP10")).resolves.toBe(true);
    expect(writeText).toHaveBeenCalledWith("VIP10");
  });

  it("falls back to document.execCommand when clipboard API rejects or is non-secure", async () => {
    const writeText = vi.fn().mockRejectedValue(new Error("Denied"));
    const select = vi.fn();
    const setAttribute = vi.fn();
    const fakeTextarea = {
      value: "",
      style: {} as Record<string, string>,
      setAttribute,
      select,
    };
    const appendChild = vi.fn();
    const removeChild = vi.fn();
    const execCommand = vi.fn().mockReturnValue(true);

    vi.stubGlobal("navigator", { clipboard: { writeText } });
    vi.stubGlobal("window", { isSecureContext: false });
    vi.stubGlobal("document", {
      body: { appendChild, removeChild },
      createElement: vi.fn().mockReturnValue(fakeTextarea),
      execCommand,
    });

    await expect(copyTextToClipboard("CHAOBAN")).resolves.toBe(true);
    expect(writeText).not.toHaveBeenCalled();
    expect(fakeTextarea.value).toBe("CHAOBAN");
    expect(setAttribute).toHaveBeenCalledWith("readonly", "true");
    expect(select).toHaveBeenCalledTimes(1);
    expect(execCommand).toHaveBeenCalledWith("copy");
    expect(appendChild).toHaveBeenCalledWith(fakeTextarea);
    expect(removeChild).toHaveBeenCalledWith(fakeTextarea);
  });
});
