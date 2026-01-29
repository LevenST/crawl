#!/bin/bash
NAMESPACE="${1:-codebase_b708_app}"
docker build -t "$NAMESPACE" .