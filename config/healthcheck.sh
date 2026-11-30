#!/usr/bin/env bash
set -eu
exec 3<>/dev/tcp/127.0.0.1/"$1"
