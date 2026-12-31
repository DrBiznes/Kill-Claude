#!/usr/bin/env bash
# Two real games on one ranch, without a display (client/dev/RanchPartyTest). About five minutes.
cd "$(dirname "$0")/.."
export KC_PARTY=ranch
mkdir -p run
# A playground world from an earlier run can stop at the backup prompt, with nobody to answer.
rm -rf build/selftest/playground-host/saves/kc_playground
timeout 900 scripts/cloud-client.sh runPlaygroundHost > run/party-host.log 2>&1 &
sleep 5
timeout 900 scripts/cloud-client.sh runPlaygroundGuest > run/party-guest.log 2>&1
wait
grep -h "\[ranchparty\]" run/party-host.log run/party-guest.log
[ "$(grep -h "\[ranchparty\] .* PASS" run/party-host.log run/party-guest.log | wc -l)" = 2 ]
