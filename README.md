# File Encryption & Decryption Tool - User Manual

## Before You Start

Use AES if you want to protect files with a password. Use RSA if you want to work with public and private keys.

Keep your passwords and private keys safe. If you lose them, the app cannot recover them later.

## How To Encrypt A File

1. Open **Encrypt** from the left menu.
2. Drop your file into the upload area, or use **Browse Files** to choose it.
3. Pick the algorithm you want to use.
4. If you choose AES, select a key size, type your password, and confirm it.
5. If you choose RSA, paste a public key or load one from Key Management.
6. Click **Encrypt Files**.
7. Wait until the status message says the work is finished.

AES is the easiest choice for personal files. RSA is useful when another person will decrypt the file with their private key.

## How To Decrypt A File

1. Open **Decrypt** from the left menu.
2. Add the encrypted file using the drop zone or **Browse Files**.
3. Choose the same algorithm that was used to encrypt the file.
4. For AES, enter the original password exactly as it was written.
5. For RSA, paste the matching private key or load it from Key Management.
6. Click **Decrypt Files**.
7. Wait for the final status message.

If the password or private key is wrong, the file cannot be decrypted.

## How To Use Key Management

1. Open **Key Management** from the left menu.
2. Give the key a name that will be easy to recognize later.
3. Choose the RSA key size you want to create.
4. Generate the key pair and save it in the app.
5. Use the public key when encrypting.
6. Use the private key when decrypting files made with the matching public key.

You can share a public key, but keep the private key only for yourself.

## History

Click **History** to review previous encryption and decryption activity, including file names, algorithms, dates, and results.
