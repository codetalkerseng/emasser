# eMASSer Security Guide

## Overview

This guide explains the credential security options available in eMASSer and recommends best practices for different use cases.

---

## 🔒 Security Options

### Option 1: Windows Credential Manager (Recommended) ⭐

**Security Level:** ✅✅✅✅✅ **Excellent**

Windows Credential Manager stores credentials encrypted using Windows Data Protection API (DPAPI), which uses:
- Your Windows login credentials as the encryption key
- Hardware-based encryption when TPM is available
- Per-user encryption (credentials are isolated per Windows user)

**Pros:**
- ✅ Credentials encrypted at rest
- ✅ OS-level security (same as browser saved passwords)
- ✅ No plain text files
- ✅ Integrated with Windows Security
- ✅ Supports credential rotation without changing code
- ✅ Can be managed through Windows UI

**Cons:**
- ❌ Windows-only (not cross-platform)
- ❌ Credentials tied to Windows user account
- ❌ Requires Windows Credential Manager access

**Setup:**
```bash
# Interactive configuration wizard
java -jar emasser-1.0.0.jar configure --secure

# Or standalone:
emasser.exe configure --secure
```

**What it does:**
1. Prompts for your eMASS credentials interactively
2. Stores them encrypted in Windows Credential Manager
3. Creates `.emasser-secure` marker file (no sensitive data)
4. Application automatically uses secure storage

**Viewing/Managing:**
- Open: Control Panel → Credential Manager → Windows Credentials
- Look for entries starting with "emasser:"
- You can manually edit, backup, or delete credentials

---

### Option 2: Encrypted .env File (Good Balance)

**Security Level:** ✅✅✅✅ **Good**

Store credentials in an encrypted file that requires a master password.

**Implementation** (requires adding encryption library):

```xml
<!-- Add to pom.xml -->
<dependency>
    <groupId>org.jasypt</groupId>
    <artifactId>jasypt</artifactId>
    <version>1.9.3</version>
</dependency>
```

**Pros:**
- ✅ Cross-platform
- ✅ Encrypted at rest
- ✅ Portable (can copy to other machines)
- ✅ Master password controls access

**Cons:**
- ❌ Need to enter master password each time
- ❌ Master password must be remembered/stored
- ❌ More complex setup

---

### Option 3: Plain .env File (Current Default)

**Security Level:** ✅✅ **Basic**

Store credentials in plain text `.env` file.

**Setup:**
```bash
java -jar emasser-1.0.0.jar configure --env-file
# Or just:
java -jar emasser-1.0.0.jar configure
```

**Pros:**
- ✅ Simple and straightforward
- ✅ Cross-platform
- ✅ Easy to edit manually
- ✅ Common practice for CLI tools

**Cons:**
- ❌ Credentials in plain text
- ❌ Vulnerable if file system is compromised
- ❌ Risk of accidental git commits

**Mitigation Strategies:**
1. Set restrictive file permissions (Unix: `chmod 600 .env`)
2. Add `.env` to `.gitignore` (already done)
3. Store in user profile directory, not project directory
4. Use file encryption (BitLocker, FileVault)

---

### Option 4: Environment Variables

**Security Level:** ✅✅✅ **Moderate**

Set credentials as system environment variables.

**Setup:**
```batch
# Windows
setx EMASSER_API_KEY "your-api-key"
setx EMASSER_HOST_URL "emass.example.mil"
# ... etc

# Linux/Mac
export EMASSER_API_KEY="your-api-key"
export EMASSER_HOST_URL="emass.example.mil"
```

**Pros:**
- ✅ No files to manage
- ✅ System-level management
- ✅ Works with all programming languages

**Cons:**
- ❌ Visible to other processes (on some systems)
- ❌ Stored in plain text in shell history
- ❌ Can be accidentally exposed in logs

---

### Option 5: External Secret Management (Enterprise)

**Security Level:** ✅✅✅✅✅ **Excellent**

Integrate with enterprise secret management systems.

**Options:**
- Azure Key Vault
- AWS Secrets Manager
- HashiCorp Vault
- CyberArk

**Pros:**
- ✅ Enterprise-grade security
- ✅ Centralized management
- ✅ Audit logging
- ✅ Automatic rotation
- ✅ Role-based access control

**Cons:**
- ❌ Requires enterprise infrastructure
- ❌ More complex setup
- ❌ May require network connectivity
- ❌ Additional costs

**Would require custom implementation** (contact if needed)

---

## 📋 Best Practices by Use Case

### For Individual Developers (Windows)
**Recommendation:** Windows Credential Manager

```bash
# Setup once:
emasser.exe configure --secure

# Then use normally:
emasser.exe get systems
```

**Why:** Best balance of security and convenience.

---

### For Shared/Team Machines
**Recommendation:** Encrypted .env with rotation policy

**Best practices:**
1. Use encrypted .env file
2. Each user has their own credentials
3. Rotate credentials regularly (quarterly)
4. Don't share credentials between users
5. Use audit logging

---

### For CI/CD Pipelines
**Recommendation:** Environment variables from secret store

```yaml
# Example: GitHub Actions
- name: Run eMASS commands
  env:
    EMASSER_API_KEY: ${{ secrets.EMASSER_API_KEY }}
    EMASSER_HOST_URL: ${{ secrets.EMASSER_HOST_URL }}
    # ... other secrets
  run: |
    java -jar emasser.jar get systems
```

**Why:** CI systems have their own secret management.

---

### For Production Automation
**Recommendation:** External Secret Management (Vault/Key Vault)

**Why:** Enterprise requirements for:
- Audit trails
- Automatic rotation
- Centralized management
- Compliance

---

## 🛡️ Additional Security Measures

### 1. Certificate Security

Your PKI certificates are equally sensitive as credentials.

**Best practices:**
```bash
# Windows - encrypt folder containing certificates
cipher /e C:\path\to\certs

# Linux - restrict permissions
chmod 600 /path/to/key.pem
chmod 644 /path/to/cert.pem
```

**Certificate password:**
- Use strong, unique password (12+ characters)
- Store password same as API key (Credential Manager recommended)
- Never hardcode in scripts

---

### 2. API Key Rotation

Rotate API keys regularly:

```bash
# 1. Register for new API key
emasser.exe post register -f register.json

# 2. Update stored credentials
emasser.exe configure --secure
# (Will prompt for new API key)

# 3. Test new key
emasser.exe get systems

# 4. Revoke old key (through eMASS web interface)
```

**Recommended rotation schedule:**
- Production: Every 90 days
- Development: Every 180 days
- Shared accounts: Every 30 days

---

### 3. Access Control

**Principle of Least Privilege:**
- Only grant eMASS permissions needed for the task
- Use read-only accounts where possible
- Separate accounts for dev/test/prod

**User UID:**
- Each person should have their own eMASS user account
- Don't share EMASSER_USER_UID values
- Track who has access

---

### 4. Audit Logging

Enable audit logging in production:

**In .env or Credential Manager:**
```properties
EMASSER_DEBUGGING=true
```

**Log sensitive operations:**
```bash
# Log to file with timestamp
emasser.exe post poams --system-id 123 -f poam.json >> logs/emasser_$(date +%Y%m%d).log 2>&1
```

**Review logs regularly** for:
- Unauthorized access attempts
- Unusual API patterns
- Failed authentications

---

### 5. Network Security

**Use VPN when required:**
```properties
# In .env - verify SSL certificates in production
EMASSER_VERIFY_SSL=true
EMASSER_VERIFY_SSL_HOST=true
```

**Self-signed certificates:**
- Only disable SSL verification in isolated dev/test environments
- Never in production
- Document why verification is disabled

---

## 🔐 Migration Guide

### From .env File → Windows Credential Manager

```bash
# 1. Backup current .env file
copy .env .env.backup

# 2. Run secure configuration
emasser.exe configure --secure

# 3. Test it works
emasser.exe get systems

# 4. Securely delete old .env file
# Windows:
cipher /w .env

# Or just delete (credentials still in Recycle Bin):
del .env
```

### From Windows Credential Manager → .env File

```bash
# 1. Remove secure storage marker
del .emasser-secure

# 2. Create new .env file
emasser.exe configure --env-file

# 3. Remove credentials from Credential Manager
# Windows UI: Control Panel → Credential Manager
# Or command line:
cmdkey /delete:emasser:EMASSER_API_KEY
cmdkey /delete:emasser:EMASSER_HOST_URL
# ... etc
```

---

## ⚠️ Security Warnings

### Never Do This:

❌ **Don't commit credentials to git:**
```bash
# Always in .gitignore:
.env
*.pem
*.p12
```

❌ **Don't email credentials:**
- Use secure sharing tools (1Password, LastPass, etc.)
- Or phone call + password manager

❌ **Don't log sensitive data:**
```bash
# Bad:
echo "API Key: $EMASSER_API_KEY"

# Good:
echo "Testing API connectivity..."
```

❌ **Don't share screens with credentials visible:**
- Hide .env files when screen sharing
- Clear terminal before sharing

❌ **Don't store in cloud sync folders (unless encrypted):**
- Avoid: Dropbox, Google Drive, OneDrive
- OK if using encrypted .env or Credential Manager

---

## 🎯 Quick Reference

| Use Case | Recommended Method | Setup Difficulty | Security Level |
|----------|-------------------|------------------|----------------|
| Windows Personal | Windows Credential Manager | Easy | ⭐⭐⭐⭐⭐ |
| Linux/Mac Personal | .env with file permissions | Easy | ⭐⭐⭐ |
| Shared Windows Machine | Windows Credential Manager (per user) | Easy | ⭐⭐⭐⭐⭐ |
| CI/CD Pipeline | Environment variables | Medium | ⭐⭐⭐⭐ |
| Production Automation | External Secret Manager | Hard | ⭐⭐⭐⭐⭐ |
| Quick Testing | .env file | Very Easy | ⭐⭐ |

---

## 🆘 Troubleshooting Security Issues

### "Failed to retrieve credential from secure storage"

**Solution:**
```bash
# Verify you're on Windows
systeminfo

# Re-run configuration
emasser.exe configure --secure

# Or fall back to .env
del .emasser-secure
emasser.exe configure --env-file
```

### "Certificate file not found"

**Solution:**
```bash
# Check full path is correct (use absolute paths)
# Windows example:
EMASSER_CERT_FILE_PATH=C:\Users\YourName\certs\client.pem

# Not relative paths like:
EMASSER_CERT_FILE_PATH=./certs/client.pem
```

### "Permission denied reading .env file"

**Solution:**
```bash
# Windows - check file isn't encrypted by another user
icacls .env

# Linux - set correct permissions
chmod 600 .env
```

---

## 📞 Getting Help

For security-related questions:
1. Review this guide
2. Check the main README.md
3. Open GitHub issue (don't include credentials!)
4. Email: saf@groups.mitre.org

---

## 📚 Additional Resources

- [Windows Credential Manager Documentation](https://docs.microsoft.com/en-us/windows/security/identity-protection/credential-guard/)
- [NIST Password Guidelines](https://pages.nist.gov/800-63-3/sp800-63b.html)
- [OWASP Credential Storage Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)
- [eMASS API Documentation](https://mitre.github.io/emass_client/docs/redoc/)

---

**Last Updated:** November 2025
**Version:** 1.0.0
