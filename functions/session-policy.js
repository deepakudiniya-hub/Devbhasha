'use strict';
function eligibleProvider(p) {
  return !!p && p.status === 'APPROVED' && p.isVerified === true && p.isOnline === true
    && p.isAvailable !== false && !p.blocked && !p.disabled && !p.deletionPending
    && !p.suspended && !p.isSuspended
    && String(p.accountStatus || '').trim().toLowerCase() !== 'suspended';
}
function validRates(rates) {
  if (typeof rates === 'number') {
    return Number.isInteger(rates) && rates >= 5 && rates <= 100;
  }
  const cp = rates?.chatPricePerMin;
  const cop = rates?.callPricePerMin;
  const sp = rates?.sessionPrice30Min;
  const okChat = cp == null || (Number.isInteger(cp) && cp >= 5 && cp <= 100);
  const okCall = cop == null || (Number.isInteger(cop) && cop >= 5 && cop <= 100);
  const okSession = sp == null || (Number.isInteger(sp) && sp >= 199 && sp <= 2999);
  return okChat && okCall && okSession;
}
function settlement(s, now) {
  const ms = v => v?.toMillis?.() || Number(v) || 0;
  const started = ms(s.startedAt);
  const endsAtMs = ms(s.endsAt);
  const effectiveNow = endsAtMs > started ? Math.min(now, endsAtMs) : now;
  const elapsed = started ? Math.max(0, effectiveNow - started) : 0;
  const used = s.providerAccepted === true && started > 0;
  const minutes = used ? Math.max(1, Math.ceil(elapsed / 60000)) : 0;
  const isFixedSession = s.type === 'SESSION_30';
  const amountPaise = Number.isSafeInteger(s.amountPaise) ? s.amountPaise : 0;
  const held = Number.isSafeInteger(s.reservedPaise)
    ? s.reservedPaise
    : (isFixedSession ? amountPaise : 0);
  const pricePerMin = s.pricePerMinPaise;
  if (!isFixedSession && (!Number.isInteger(pricePerMin) || pricePerMin <= 0)) {
    throw new Error('Invalid pricePerMinPaise for per-minute session.');
  }

  let charged = 0;
  let payout = 0;
  const share = Number.isInteger(s.sharePercent) && s.sharePercent >= 0 && s.sharePercent <= 100 ? s.sharePercent : 60;

  if (isFixedSession) {
    charged = used ? Math.min(held, amountPaise) : 0;
    payout = Math.floor(charged * share / 100);
  } else if (s.isFreeTrial) {
    const subsidy = used && s.seekerParticipated === true && s.providerParticipated === true ? 5000 : 0;
    const paidMinutes = Math.max(0, minutes - 5);
    const paidCharge = paidMinutes * pricePerMin;
    charged = Number.isSafeInteger(s.reservedPaise) ? Math.min(held, paidCharge) : paidCharge;
    payout = subsidy + Math.floor(charged * share / 100);
  } else {
    const rawCharged = minutes * pricePerMin;
    charged = Number.isSafeInteger(s.reservedPaise) ? Math.min(held, rawCharged) : rawCharged;
    payout = Math.floor(charged * share / 100);
  }

  const refund = Number.isSafeInteger(s.reservedPaise) ? Math.max(0, held - charged) : 0;
  return {charged, refund, minutes, payout};
}
module.exports = {eligibleProvider, settlement, validRates};
