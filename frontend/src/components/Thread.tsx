"use client";

import { useEffect, useRef, type RefObject } from "react";
import { formatDay, formatTime, senderLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import type { MessageView } from "@/lib/types";

type Props = {
  messages: MessageView[];
  /** The bar fixed below the thread, which the newest message must clear. */
  composer: RefObject<HTMLElement | null>;
  className?: string;
};

/** The customer speaks in large type on the left; whoever answers speaks in reading size, set to the right. */
export function Thread({ messages, composer, className = "" }: Props) {
  const { t, locale } = useI18n();
  const end = useRef<HTMLLIElement>(null);
  const lastId = messages.at(-1)?.id;

  useEffect(() => {
    if (!lastId || !end.current || !composer.current) return;
    const covered = composer.current.offsetHeight + parseFloat(getComputedStyle(composer.current).bottom);
    end.current.style.scrollMarginBottom = `${covered}px`;
    end.current.scrollIntoView({ block: "end" });
  }, [lastId, composer]);

  return (
    <ol className={className} aria-label={t.conversations}>
      {messages.map((message, index) => {
        const day = formatDay(message.createdAt, locale);
        const newDay = index === 0 || day !== formatDay(messages[index - 1].createdAt, locale);
        const incoming = message.direction === "IN";
        return (
          <li key={message.id}>
            {newDay && <p className={`pt-3 text-soft ${index > 0 ? "border-t border-line" : ""}`}>{day}</p>}
            <div className={`py-3 ${incoming ? "max-w-[34rem]" : "ml-[12%] max-w-[34rem] md:ml-[34%]"}`}>
              <p className={`whitespace-pre-line break-words ${incoming ? "text-[1.375rem] leading-[1.25] font-medium tracking-[-0.03em] md:text-[1.625rem]" : ""}`}>
                {message.body}
              </p>
              <p className="mt-1 text-[0.9375rem] text-soft">{senderLabel(message, locale)}, {formatTime(message.createdAt, locale)}</p>
            </div>
          </li>
        );
      })}
      <li ref={end} aria-hidden />
    </ol>
  );
}
