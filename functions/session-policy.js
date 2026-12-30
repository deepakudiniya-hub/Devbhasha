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
const CALL_TYPES = ['DREAM_CALL', 'CALL_PER_MIN', 'SESSION_30'];

function settlementBreakdown(s, now, overrideEndMs) {
  const ms = v => v?.toMillis?.() || Number(v) || 0;
  const acceptedAtMs = ms(s.acceptedAt);
  const rawStarted = ms(s.startedAt);
  const isCall = CALL_TYPES.includes(s.type);
  let started = rawStarted;
  const seekerJoinedAtMs = ms(s.seekerJoinedAt);
  if (isCall && s.providerAccepted === true && acceptedAtMs > 0 && seekerJoinedAtMs > 0) {
    const capStart = acceptedAtMs + 30000;
    if (rawStarted > 0) {
      started = Math.min(rawStarted, capStart);
    } else if (now >= capStart) {
      started = capStart;
    }
  } else if (isCall && seekerJoinedAtMs === 0) {
    started = 0;
  }
  const endsAtMs = ms(s.endsAt);
  let effectiveNow = endsAtMs > started ? Math.min(now, endsAtMs) : now;
  if (Number.isFinite(overrideEndMs) && overrideEndMs > 0) {
    effectiveNow = Math.min(effectiveNow, overrideEndMs);
  }
  const elapsed = started ? Math.max(0, effectiveNow - started) : 0;
  const used = s.providerAccepted === true && started > 0;
  const minutes = used ? Math.max(1, Math.ceil(elapsed / 60000)) : 0;
  const isFixedSession = s.type === 'SESSION_30';
  const amountPaise = Number.isSafeInteger(s.amountPaise) ? s.amountPaise : 0;
  const held = Number.isSafeInteger(s.reservedPaise)
    ? s.reservedPaise
    : (isFixedSession ? amountPaise : 0);
  const bonusHeld = Number.isSafeInteger(s.bonusReservedPaise) && s.bonusReservedPaise > 0
    ? Math.min(held, s.bonusReservedPaise)
    : 0;
  const paidHeld = Math.max(0, held - bonusHeld);
  const pricePerMin = s.pricePerMinPaise;
  if (!isFixedSession && (!Number.isInteger(pricePerMin) || pricePerMin <= 0)) {
    throw new Error('Invalid pricePerMinPaise for per-minute session.');
  }

  let charged = 0;
  let bonusCharged = 0;
  let paidCharged = 0;
  let payout = 0;
  const share = 50; // Hard lock: 50:50 revenue split

  if (isFixedSession) {
    charged = used ? Math.min(held, amountPaise) : 0;
    bonusCharged = Math.min(bonusHeld, charged);
    paidCharged = Math.max(0, charged - bonusCharged);
    payout = Math.floor(charged * share / 100);
  } else if (s.isFreeTrial) {
    const subsidy = used && s.seekerParticipated === true && s.providerParticipated === true ? 5000 : 0;
    const paidMinutes = Math.max(0, minutes - 5);
    const paidCharge = paidMinutes * pricePerMin;
    charged = Number.isSafeInteger(s.reservedPaise) ? Math.min(held, paidCharge) : paidCharge;
    bonusCharged = Math.min(bonusHeld, charged);
    paidCharged = Math.max(0, charged - bonusCharged);
    payout = subsidy + Math.floor(paidCharged * share / 100);
  } else {
    const rawCharged = minutes * pricePerMin;
    charged = Number.isSafeInteger(s.reservedPaise) ? Math.min(held, rawCharged) : rawCharged;
    bonusCharged = Math.min(bonusHeld, charged);
    paidCharged = Math.max(0, charged - bonusCharged);
    payout = Math.floor(paidCharged * share / 100);
  }

  const refund = Number.isSafeInteger(s.reservedPaise) ? Math.max(0, held - charged) : 0;
  const bonusRefund = Math.max(0, bonusHeld - bonusCharged);
  const paidRefund = Math.max(0, paidHeld - paidCharged);
  return { charged, refund, minutes, payout, bonusCharged, paidCharged, bonusRefund, paidRefund, bonusHeld, paidHeld };
}

function settlement(s, now, overrideEndMs) {
  const { charged, refund, minutes, payout } = settlementBreakdown(s, now, overrideEndMs);
  return { charged, refund, minutes, payout };
}

module.exports = { eligibleProvider, settlement, settlementBreakdown, validRates };
