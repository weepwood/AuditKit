# Security Policy

Audit logs often contain sensitive operational data. Deployments should:

- keep the query/export API disabled unless it is protected by application authorization;
- restrict archive-directory permissions to the service account;
- customize the masking key list for domain-specific secrets and identifiers;
- use database encryption, backup encryption, and transport encryption where required;
- never treat a Trace ID as an authentication credential.

Report vulnerabilities privately through GitHub Security Advisories for this repository.
