#!/usr/bin/env python3
"""
Mock AppConfig Agent for local development and testing.
Simulates the AWS AppConfig Agent API running on localhost:2772.

This script provides a simple HTTP server that returns AZ-specific configuration
similar to what the real AppConfig Agent would provide.

Usage:
    python3 mock-appconfig-agent.py [--port PORT] [--az AZ_NAME]

Examples:
    python3 mock-appconfig-agent.py
    python3 mock-appconfig-agent.py --port 2772 --az us-east-1a
    python3 mock-appconfig-agent.py --az us-east-1b
"""

import json
import argparse
from http.server import HTTPServer, BaseHTTPRequestHandler
from datetime import datetime

# Sample configuration with AZ-specific overrides
CONFIG_DATA = {
    "default": {
        "keepaliveEnabled": True,
        "readinessEnabled": True,
        "databaseHealthEnabled": True,
        "externalServiceHealthEnabled": True,
        "simulateFailure": False,
        "failureRate": 0.0,
        "responseDelay": 0
    },
    "us-east-1a": {
        "keepaliveEnabled": True,
        "readinessEnabled": True,
        "databaseHealthEnabled": True,
        "externalServiceHealthEnabled": True,
        "simulateFailure": False,
        "failureRate": 0.0,
        "responseDelay": 0
    },
    "us-east-1b": {
        "keepaliveEnabled": True,
        "readinessEnabled": True,
        "databaseHealthEnabled": True,
        "externalServiceHealthEnabled": False,
        "simulateFailure": True,
        "failureRate": 0.1,
        "responseDelay": 100
    },
    "us-east-1c": {
        "keepaliveEnabled": True,
        "readinessEnabled": False,
        "databaseHealthEnabled": False,
        "externalServiceHealthEnabled": True,
        "simulateFailure": False,
        "failureRate": 0.0,
        "responseDelay": 500
    },
    "lastUpdated": datetime.now().isoformat()
}


class AppConfigAgentHandler(BaseHTTPRequestHandler):
    """HTTP request handler that simulates AppConfig Agent responses."""

    def do_GET(self):
        """Handle GET requests for configuration."""
        if '/applications/' in self.path and '/configurations/' in self.path:
            # Valid AppConfig Agent request path
            self.send_response(200)
            self.send_header('Content-Type', 'application/json')
            self.end_headers()

            # Return the full configuration with all AZ variants
            config_json = json.dumps(CONFIG_DATA, indent=2)
            self.wfile.write(config_json.encode('utf-8'))

            print(f"[{datetime.now().strftime('%Y-%m-%d %H:%M:%S')}] Configuration served: {self.path}")
        else:
            # Invalid path
            self.send_response(404)
            self.send_header('Content-Type', 'application/json')
            self.end_headers()
            error = {"error": "Not Found", "message": "Invalid AppConfig path"}
            self.wfile.write(json.dumps(error).encode('utf-8'))

    def log_message(self, format, *args):
        """Override to format log messages."""
        print(f"[{datetime.now().strftime('%Y-%m-%d %H:%M:%S')}] {format % args}")


def update_config_for_az(az_name):
    """Update the mock configuration to highlight a specific AZ."""
    if az_name and az_name in CONFIG_DATA:
        print(f"Mock AppConfig Agent configured to highlight AZ: {az_name}")
        # You can adjust the configuration here if needed for testing
    else:
        print(f"Using default configuration (all AZs available)")


def main():
    parser = argparse.ArgumentParser(description='Mock AppConfig Agent for local development')
    parser.add_argument('--port', type=int, default=2772,
                       help='Port to run the mock agent on (default: 2772)')
    parser.add_argument('--az', type=str, default=None,
                       help='Availability Zone to simulate (optional)')

    args = parser.parse_args()

    update_config_for_az(args.az)

    server_address = ('', args.port)
    httpd = HTTPServer(server_address, AppConfigAgentHandler)

    print(f"\n{'='*70}")
    print(f"Mock AppConfig Agent starting...")
    print(f"Listening on: http://localhost:{args.port}")
    print(f"{'='*70}")
    print(f"\nAvailable AZ configurations:")
    for az_key in CONFIG_DATA.keys():
        if az_key != "lastUpdated":
            print(f"  - {az_key}")
    print(f"\nTo use this with your application:")
    print(f"  1. Start this mock agent: python3 mock-appconfig-agent.py")
    print(f"  2. Start your Spring Boot app with APPCONFIG_AGENT_URL=http://localhost:2772")
    print(f"\nPress Ctrl+C to stop\n")
    print(f"{'='*70}\n")

    try:
        httpd.serve_forever()
    except KeyboardInterrupt:
        print(f"\n\n{'='*70}")
        print("Mock AppConfig Agent stopped")
        print(f"{'='*70}\n")
        httpd.shutdown()


if __name__ == '__main__':
    main()
